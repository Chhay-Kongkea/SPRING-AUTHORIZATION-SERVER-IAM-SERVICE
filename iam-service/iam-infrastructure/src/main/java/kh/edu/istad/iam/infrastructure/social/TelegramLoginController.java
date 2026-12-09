package kh.edu.istad.iam.infrastructure.social;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import kh.edu.istad.iam.domain.usecase.LoadUserForAuthenticationUseCase;
import kh.edu.istad.iam.domain.port.out.IdentityRepository;
import kh.edu.istad.iam.domain.valueobject.IdentityProvider;
import kh.edu.istad.iam.infrastructure.security.IamPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;

@Controller
public class TelegramLoginController {
    private final String botToken;
    private final FederatedIdentityProvisioner provisioner;
    private final LoadUserForAuthenticationUseCase loadUser;
    private final JdbcTemplate jdbcTemplate;
    private final IdentityRepository identityRepository;
    private final TelegramPendingRegistrationService pendingRegistration;

    public TelegramLoginController(@Value("${iam.telegram.bot-token:}") String botToken,
            FederatedIdentityProvisioner provisioner,
            LoadUserForAuthenticationUseCase loadUser, JdbcTemplate jdbcTemplate,
            IdentityRepository identityRepository, TelegramPendingRegistrationService pendingRegistration) {
        this.botToken = botToken;
        this.provisioner = provisioner;
        this.loadUser = loadUser;
        this.jdbcTemplate = jdbcTemplate;
        this.identityRepository = identityRepository;
        this.pendingRegistration = pendingRegistration;
    }

    @GetMapping("/auth/telegram/callback")
    public String callback(@RequestParam Map<String, String> data,
            HttpServletRequest request, HttpServletResponse response) {
        if (botToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Telegram login is not configured");
        }
        String suppliedHash = data.get("hash");
        String authDate = data.get("auth_date");
        String id = data.get("id");
        if (suppliedHash == null || authDate == null || id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Telegram authentication payload is incomplete");
        }
        long timestamp;
        try {
            timestamp = Long.parseLong(authDate);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Telegram auth_date");
        }
        long age = Instant.now().getEpochSecond() - timestamp;
        if (age < -60 || age > 86_400) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Telegram login data has expired");
        }
        if (!MessageDigest.isEqual(
                suppliedHash.getBytes(StandardCharsets.UTF_8),
                telegramHash(data).getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Telegram signature");
        }

        jdbcTemplate.update("DELETE FROM telegram_auth_replays WHERE used_at < CURRENT_TIMESTAMP - INTERVAL '1 day'");
        try {
            jdbcTemplate.update("INSERT INTO telegram_auth_replays(telegram_hash) VALUES (?)", suppliedHash);
        } catch (DuplicateKeyException replay) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Telegram login payload was already used");
        }

        Authentication current = SecurityContextHolder.getContext().getAuthentication();
        boolean linking = current != null && current.isAuthenticated()
                && current.getPrincipal() instanceof IamPrincipal;

        Map<String, Object> attributes = new TreeMap<>(data);
        // Telegram does not provide email. It is collected and verified in a
        // separate server-rendered form; never accept it from this callback.
        attributes.put("email_verified", false);
        String displayName = (data.getOrDefault("first_name", "") + " "
                + data.getOrDefault("last_name", "")).trim();
        attributes.put("name", displayName.isBlank() ? "Telegram user " + id : displayName);
        if (data.get("username") != null) attributes.put("preferred_username", data.get("username"));
        if (data.get("photo_url") != null) attributes.put("picture", data.get("photo_url"));

        if (linking) {
            IamPrincipal existing = (IamPrincipal) current.getPrincipal();
            provisioner.link(existing.userId(), IdentityProvider.TELEGRAM, id, attributes);
            return "redirect:/profile/accounts?linked";
        }

        if (identityRepository.findByProviderAndSubject(IdentityProvider.TELEGRAM, id).isEmpty()) {
            String pendingToken = pendingRegistration.create(id, attributes);
            return "redirect:/auth/telegram/email?token=" + pendingToken;
        }

        var user = provisioner.provision(IdentityProvider.TELEGRAM, id, attributes);
        authenticate(user.username(), attributes, request, response);
        return "redirect:/";
    }

    @GetMapping("/auth/telegram/email")
    public String emailForm(@RequestParam("token") String token, org.springframework.ui.Model model) {
        model.addAttribute("token", token);
        model.addAttribute("error", "");
        return "telegram-email-completion";
    }

    @PostMapping("/auth/telegram/email")
    public String submitEmail(@RequestParam("token") String token, @RequestParam("email") String email,
                              org.springframework.ui.Model model) {
        try {
            pendingRegistration.requestEmail(token, email);
            return "redirect:/auth/telegram/verification-sent";
        } catch (IllegalArgumentException | IllegalStateException | kh.edu.istad.iam.domain.exception.ConflictDomainException exception) {
            model.addAttribute("token", token);
            model.addAttribute("error", exception.getMessage());
            return "telegram-email-completion";
        }
    }

    @GetMapping("/auth/telegram/verification-sent")
    public String verificationSent() {
        return "telegram-verification-sent";
    }

    @GetMapping("/auth/telegram/verify")
    public String verify(@RequestParam("token") String token, HttpServletRequest request, HttpServletResponse response) {
        var user = pendingRegistration.verify(token);
        authenticate(user.username(), Map.of(), request, response);
        return "redirect:/";
    }

    private void authenticate(String username, Map<String, Object> attributes,
                              HttpServletRequest request, HttpServletResponse response) {
        IamPrincipal principal = new IamPrincipal(loadUser.execute(username), attributes);
        var authentication = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, request, response);
    }

    private String telegramHash(Map<String, String> data) {
        try {
            String dataCheckString = new TreeMap<>(data).entrySet().stream()
                    .filter(entry -> !"hash".equals(entry.getKey()))
                    .map(entry -> entry.getKey() + "=" + entry.getValue())
                    .reduce((left, right) -> left + "\n" + right)
                    .orElse("");
            byte[] secretKey = MessageDigest.getInstance("SHA-256")
                    .digest(botToken.getBytes(StandardCharsets.UTF_8));
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey, "HmacSHA256"));
            byte[] digest = mac.doFinal(dataCheckString.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to verify Telegram authentication payload", exception);
        }
    }
}
