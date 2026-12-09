package kh.edu.istad.iam.infrastructure.social;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import kh.edu.istad.iam.domain.exception.ConflictDomainException;
import kh.edu.istad.iam.domain.result.FederatedUserResult;
import kh.edu.istad.iam.domain.port.out.UserRepository;
import kh.edu.istad.iam.domain.valueobject.IdentityProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.HexFormat;

@Service
public class TelegramPendingRegistrationService {
    private static final Duration PENDING_TTL = Duration.ofMinutes(15);
    private static final Duration VERIFICATION_TTL = Duration.ofMinutes(15);

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final FederatedIdentityProvisioner provisioner;
    private final UserRepository userRepository;
    private final JavaMailSender mailSender;
    private final String mailFrom;
    private final String publicBaseUrl;
    private final SecureRandom secureRandom = new SecureRandom();

    public TelegramPendingRegistrationService(JdbcTemplate jdbcTemplate,
                                               FederatedIdentityProvisioner provisioner,
                                               UserRepository userRepository,
                                               JavaMailSender mailSender,
                                               @Value("${iam.mail.from:}") String mailFrom,
                                               @Value("${iam.public-base-url:http://localhost:9000}") String publicBaseUrl) {
        this.jdbcTemplate = jdbcTemplate;
        this.provisioner = provisioner;
        this.userRepository = userRepository;
        this.mailSender = mailSender;
        this.mailFrom = mailFrom;
        this.publicBaseUrl = publicBaseUrl;
    }

    @Transactional
    public String create(String providerSubject, Map<String, Object> attributes) {
        String token = randomToken();
        try {
            jdbcTemplate.update("DELETE FROM telegram_pending_registrations WHERE expires_at < CURRENT_TIMESTAMP OR used_at IS NOT NULL");
            jdbcTemplate.update("INSERT INTO telegram_pending_registrations(token_hash, provider_subject, attributes, expires_at) VALUES (?, ?, ?::jsonb, ?)",
                    hash(token), providerSubject, objectMapper.writeValueAsString(attributes), Instant.now().plus(PENDING_TTL));
            return token;
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to start Telegram registration", exception);
        }
    }

    @Transactional
    public void requestEmail(String pendingToken, String email) {
        String normalized = normalizeEmail(email);
        if (userRepository.existsByEmail(normalized)) {
            throw new ConflictDomainException("An account with this email already exists. Sign in and link Telegram from your profile.");
        }
        Map<String, Object> row = findPending(pendingToken);
        if (row == null) throw new IllegalArgumentException("Telegram registration has expired");
        String verificationToken = randomToken();
        try {
            jdbcTemplate.update("UPDATE telegram_pending_registrations SET email = ?, verification_token_hash = ?, verification_expires_at = ? WHERE token_hash = ? AND used_at IS NULL",
                    normalized, hash(verificationToken), Instant.now().plus(VERIFICATION_TTL), hash(pendingToken));
            sendVerificationEmail(normalized, verificationToken);
        } catch (ConflictDomainException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to send email verification", exception);
        }
    }

    @Transactional
    public FederatedUserResult verify(String verificationToken) {
        Map<String, Object> row = jdbcTemplate.query("SELECT provider_subject, attributes, email FROM telegram_pending_registrations WHERE verification_token_hash = ? AND verification_expires_at > CURRENT_TIMESTAMP AND used_at IS NULL FOR UPDATE",
                rs -> rs.next() ? Map.of("subject", rs.getString("provider_subject"), "attributes", rs.getString("attributes"), "email", rs.getString("email")) : null,
                hash(verificationToken));
        if (row == null) throw new IllegalArgumentException("Verification link is invalid or expired");
        try {
            Map<String, Object> attributes = objectMapper.readValue((String) row.get("attributes"), new TypeReference<>() {});
            attributes.put("email", row.get("email"));
            attributes.put("email_verified", true);
            FederatedUserResult result = provisioner.provision(IdentityProvider.TELEGRAM, (String) row.get("subject"), attributes);
            jdbcTemplate.update("UPDATE telegram_pending_registrations SET verified_at = CURRENT_TIMESTAMP, used_at = CURRENT_TIMESTAMP WHERE verification_token_hash = ? AND used_at IS NULL", hash(verificationToken));
            return result;
        } catch (ConflictDomainException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to complete Telegram registration", exception);
        }
    }

    private Map<String, Object> findPending(String token) {
        return jdbcTemplate.query("SELECT token_hash FROM telegram_pending_registrations WHERE token_hash = ? AND expires_at > CURRENT_TIMESTAMP AND used_at IS NULL",
                rs -> rs.next() ? Map.of("token_hash", rs.getString(1)) : null, hash(token));
    }

    private void sendVerificationEmail(String email, String token) throws MessagingException {
        if (mailFrom.isBlank()) throw new IllegalStateException("IAM_MAIL_FROM is not configured");
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
        helper.setFrom(mailFrom);
        helper.setTo(email);
        helper.setSubject("Verify your IAM email address");
        helper.setText("Verify your email address: " + publicBaseUrl + "/auth/telegram/verify?token=" + token, false);
        mailSender.send(message);
    }

    private static String normalizeEmail(String email) {
        if (email == null || !email.trim().toLowerCase(Locale.ROOT).matches("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$")) {
            throw new IllegalArgumentException("Invalid email format");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to hash registration token", exception);
        }
    }
}
