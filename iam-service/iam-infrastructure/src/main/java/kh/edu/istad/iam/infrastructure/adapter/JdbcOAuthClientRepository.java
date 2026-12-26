package kh.edu.istad.iam.infrastructure.adapter;

import kh.edu.istad.iam.domain.command.SaveOAuthClientCommand;
import kh.edu.istad.iam.domain.exception.ConflictDomainException;
import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.port.out.OAuthClientRepository;
import kh.edu.istad.iam.domain.result.OAuthClientResult;
import kh.edu.istad.iam.domain.result.RotatedClientSecretResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Repository
@Transactional
public class JdbcOAuthClientRepository implements OAuthClientRepository {
    private static final Set<String> PROTECTED_CLIENTS = Set.of("iam-react", "iam-dcr-bootstrap");
    private static final Set<String> SUPPORTED_GRANTS = Set.of(
            "authorization_code", "refresh_token", "client_credentials"
    );
    private static final Set<String> SUPPORTED_AUTH_METHODS = Set.of(
            "none", "client_secret_basic", "client_secret_post"
    );
    private static final SecureRandom RANDOM = new SecureRandom();

    private final JdbcTemplate jdbc;
    private final RegisteredClientRepository registeredClientRepository;
    private final PasswordEncoder passwordEncoder;

    public JdbcOAuthClientRepository(
            JdbcTemplate jdbc,
            RegisteredClientRepository registeredClientRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.jdbc = jdbc;
        this.registeredClientRepository = registeredClientRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OAuthClientResult> findAll(String search, Boolean enabled) {
        List<String> clientIds = jdbc.queryForList(
                "select client_id from oauth2_registered_client order by client_name asc, client_id asc",
                String.class
        );
        String q = search == null || search.isBlank() ? null : search.trim().toLowerCase(Locale.ROOT);
        List<OAuthClientResult> results = new ArrayList<>();
        for (String clientId : clientIds) {
            RegisteredClient client = registeredClientRepository.findByClientId(clientId);
            if (client == null) continue;
            OAuthClientResult mapped = map(client);
            if (enabled != null && mapped.enabled() != enabled) continue;
            if (q != null) {
                boolean matches = mapped.clientId().toLowerCase(Locale.ROOT).contains(q)
                        || mapped.clientName().toLowerCase(Locale.ROOT).contains(q)
                        || (mapped.description() != null && mapped.description().toLowerCase(Locale.ROOT).contains(q));
                if (!matches) continue;
            }
            results.add(mapped);
        }
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<OAuthClientResult> findByClientId(String clientId) {
        if (clientId == null || clientId.isBlank()) return Optional.empty();
        RegisteredClient client = registeredClientRepository.findByClientId(clientId.trim());
        return client == null ? Optional.empty() : Optional.of(map(client));
    }

    @Override
    public OAuthClientResult create(SaveOAuthClientCommand command, String actor) {
        String clientId = requireText(command.clientId(), "Client ID");
        if (!clientId.matches("^[a-zA-Z0-9._-]{3,100}$")) {
            throw new IllegalArgumentException("Client ID must be 3-100 characters (letters, digits, '.', '_', '-')");
        }
        if (registeredClientRepository.findByClientId(clientId) != null) {
            throw new ConflictDomainException("OAuth2 client already exists: " + clientId);
        }
        String clientName = requireText(command.clientName(), "Client name");
        Set<String> authMethods = normalizeAndValidateAuthMethods(command.authenticationMethods());
        Set<String> grants = normalizeAndValidateGrants(command.grantTypes());
        Set<String> redirectUris = normalizeAndValidateUris(command.redirectUris(), "Redirect URI");
        Set<String> postLogoutUris = normalizeAndValidateUris(command.postLogoutRedirectUris(), "Post-logout redirect URI");
        Set<String> scopes = normalizeScopes(command.scopes());

        validateConsistency(authMethods, grants, redirectUris, true, command.clientSecret());

        boolean isPublic = authMethods.equals(Set.of("none"));
        boolean requirePkce = isPublic || Boolean.TRUE.equals(command.requireProofKey());
        boolean requireConsent = command.requireAuthorizationConsent() == null || command.requireAuthorizationConsent();
        long accessTtl = clampTtl(command.accessTokenTtlSeconds(), 300, 60, 86400);
        long refreshTtl = clampTtl(command.refreshTokenTtlSeconds(), 86400, 300, 2592000);

        RegisteredClient.Builder builder = RegisteredClient.withId(UUID.randomUUID().toString())
                .clientId(clientId)
                .clientIdIssuedAt(Instant.now())
                .clientName(clientName)
                .clientSettings(ClientSettings.builder()
                        .requireProofKey(requirePkce)
                        .requireAuthorizationConsent(requireConsent)
                        .build())
                .tokenSettings(TokenSettings.builder()
                        .accessTokenTimeToLive(Duration.ofSeconds(accessTtl))
                        .refreshTokenTimeToLive(Duration.ofSeconds(refreshTtl))
                        .reuseRefreshTokens(false)
                        .build());

        if (!isPublic) {
            builder.clientSecret(passwordEncoder.encode(command.clientSecret().trim()));
        }
        authMethods.forEach(m -> builder.clientAuthenticationMethod(new ClientAuthenticationMethod(m)));
        grants.forEach(g -> builder.authorizationGrantType(new AuthorizationGrantType(g)));
        redirectUris.forEach(builder::redirectUri);
        postLogoutUris.forEach(builder::postLogoutRedirectUri);
        scopes.forEach(builder::scope);

        RegisteredClient saved = builder.build();
        registeredClientRepository.save(saved);
        upsertMetadata(clientId, command.enabled() == null || command.enabled(), command.description(),
                PROTECTED_CLIENTS.contains(clientId), actor);

        return map(registeredClientRepository.findByClientId(clientId));
    }

    @Override
    public OAuthClientResult update(String clientId, SaveOAuthClientCommand command, String actor) {
        RegisteredClient existing = requireExisting(clientId);
        String clientName = requireText(command.clientName(), "Client name");
        Set<String> authMethods = normalizeAndValidateAuthMethods(command.authenticationMethods());
        Set<String> grants = normalizeAndValidateGrants(command.grantTypes());
        Set<String> redirectUris = normalizeAndValidateUris(command.redirectUris(), "Redirect URI");
        Set<String> postLogoutUris = normalizeAndValidateUris(command.postLogoutRedirectUris(), "Post-logout redirect URI");
        Set<String> scopes = normalizeScopes(command.scopes());

        boolean isPublic = authMethods.equals(Set.of("none"));
        boolean requirePkce = isPublic || Boolean.TRUE.equals(command.requireProofKey());

        if ("iam-react".equals(clientId)) {
            if (!authMethods.contains("none") || !grants.contains("authorization_code") || !requirePkce) {
                throw new ConflictDomainException(
                        "iam-react must retain public client Authorization Code + PKCE configuration");
            }
            if (Boolean.FALSE.equals(command.enabled())) {
                throw new ConflictDomainException("iam-react cannot be disabled");
            }
        }

        boolean needsSecret = !isPublic && (existing.getClientSecret() == null || existing.getClientSecret().isBlank());
        validateConsistency(authMethods, grants, redirectUris, needsSecret, command.clientSecret());

        boolean requireConsent = command.requireAuthorizationConsent() == null
                ? existing.getClientSettings().isRequireAuthorizationConsent()
                : command.requireAuthorizationConsent();
        long accessTtl = clampTtl(command.accessTokenTtlSeconds(),
                existing.getTokenSettings().getAccessTokenTimeToLive().toSeconds(), 60, 86400);
        long refreshTtl = clampTtl(command.refreshTokenTtlSeconds(),
                existing.getTokenSettings().getRefreshTokenTimeToLive().toSeconds(), 300, 2592000);

        RegisteredClient.Builder builder = RegisteredClient.from(existing)
                .clientName(clientName)
                .clientAuthenticationMethods(set -> {
                    set.clear();
                    authMethods.forEach(m -> set.add(new ClientAuthenticationMethod(m)));
                })
                .authorizationGrantTypes(set -> {
                    set.clear();
                    grants.forEach(g -> set.add(new AuthorizationGrantType(g)));
                })
                .redirectUris(set -> {
                    set.clear();
                    set.addAll(redirectUris);
                })
                .postLogoutRedirectUris(set -> {
                    set.clear();
                    set.addAll(postLogoutUris);
                })
                .scopes(set -> {
                    set.clear();
                    set.addAll(scopes);
                })
                .clientSettings(ClientSettings.builder()
                        .requireProofKey(requirePkce)
                        .requireAuthorizationConsent(requireConsent)
                        .build())
                .tokenSettings(TokenSettings.builder()
                        .accessTokenTimeToLive(Duration.ofSeconds(accessTtl))
                        .refreshTokenTimeToLive(Duration.ofSeconds(refreshTtl))
                        .reuseRefreshTokens(false)
                        .build());

        if (isPublic) {
            builder.clientSecret(null);
        } else if (command.clientSecret() != null && !command.clientSecret().isBlank()) {
            builder.clientSecret(passwordEncoder.encode(command.clientSecret().trim()));
        }

        registeredClientRepository.save(builder.build());
        ClientMetadata currentMeta = readMetadata(clientId);
        boolean nextEnabled = command.enabled() == null ? currentMeta.enabled() : command.enabled();
        upsertMetadata(clientId, nextEnabled, command.description(),
                PROTECTED_CLIENTS.contains(clientId) || currentMeta.protectedClient(), actor);

        return map(registeredClientRepository.findByClientId(clientId));
    }

    @Override
    public RotatedClientSecretResult rotateSecret(String clientId, String actor) {
        RegisteredClient existing = requireExisting(clientId);
        boolean isPublic = existing.getClientAuthenticationMethods().size() == 1
                && existing.getClientAuthenticationMethods().contains(ClientAuthenticationMethod.NONE);
        if (isPublic) {
            throw new ConflictDomainException("Public PKCE clients do not use a client secret");
        }
        String newSecret = generateSecret();
        RegisteredClient updated = RegisteredClient.from(existing)
                .clientSecret(passwordEncoder.encode(newSecret))
                .build();
        registeredClientRepository.save(updated);
        ClientMetadata meta = readMetadata(clientId);
        upsertMetadata(clientId, meta.enabled(), meta.description(), meta.protectedClient(), actor);
        return new RotatedClientSecretResult(clientId, newSecret, Instant.now());
    }

    @Override
    public OAuthClientResult setEnabled(String clientId, boolean enabled, String actor) {
        RegisteredClient existing = requireExisting(clientId);
        ClientMetadata meta = readMetadata(clientId);
        if (!enabled && (PROTECTED_CLIENTS.contains(clientId) || meta.protectedClient())) {
            throw new ConflictDomainException("Protected system client cannot be disabled: " + clientId);
        }
        upsertMetadata(clientId, enabled, meta.description(), meta.protectedClient(), actor);
        return map(existing);
    }

    @Override
    public void deleteByClientId(String clientId) {
        RegisteredClient existing = requireExisting(clientId);
        ClientMetadata meta = readMetadata(clientId);
        if (PROTECTED_CLIENTS.contains(clientId) || meta.protectedClient()) {
            throw new ConflictDomainException("Protected system client cannot be deleted: " + clientId);
        }
        jdbc.update("delete from oauth2_authorization_consent where registered_client_id = ?", existing.getId());
        jdbc.update("delete from oauth2_authorization where registered_client_id = ?", existing.getId());
        jdbc.update("delete from iam_oauth2_client_metadata where client_id = ?", clientId);
        jdbc.update("delete from oauth2_registered_client where client_id = ?", clientId);
    }

    private RegisteredClient requireExisting(String clientId) {
        if (clientId == null || clientId.isBlank()) {
            throw new IllegalArgumentException("Client ID is required");
        }
        RegisteredClient existing = registeredClientRepository.findByClientId(clientId.trim());
        if (existing == null) {
            throw new NotFoundDomainException("OAuth2 client not found: " + clientId);
        }
        return existing;
    }

    private OAuthClientResult map(RegisteredClient client) {
        ClientMetadata meta = readMetadata(client.getClientId());
        return new OAuthClientResult(
                client.getId(),
                client.getClientId(),
                client.getClientName(),
                meta.description(),
                meta.enabled(),
                PROTECTED_CLIENTS.contains(client.getClientId()) || meta.protectedClient(),
                client.getClientSecret() != null && !client.getClientSecret().isBlank(),
                client.getClientSecretExpiresAt(),
                client.getClientAuthenticationMethods().stream()
                        .map(ClientAuthenticationMethod::getValue).sorted().toList(),
                client.getAuthorizationGrantTypes().stream()
                        .map(AuthorizationGrantType::getValue).sorted().toList(),
                client.getRedirectUris().stream().sorted().toList(),
                client.getPostLogoutRedirectUris().stream().sorted().toList(),
                client.getScopes().stream().sorted().toList(),
                client.getClientSettings().isRequireProofKey(),
                client.getClientSettings().isRequireAuthorizationConsent(),
                client.getTokenSettings().getAccessTokenTimeToLive().toSeconds(),
                client.getTokenSettings().getRefreshTokenTimeToLive().toSeconds(),
                client.getClientIdIssuedAt(),
                meta.updatedAt()
        );
    }

    private ClientMetadata readMetadata(String clientId) {
        return jdbc.query("""
                select enabled, description, is_protected, updated_at
                  from iam_oauth2_client_metadata
                 where client_id = ?
                """, (rs, n) -> new ClientMetadata(
                rs.getBoolean("enabled"),
                rs.getString("description"),
                rs.getBoolean("is_protected"),
                rs.getTimestamp("updated_at") == null ? null : rs.getTimestamp("updated_at").toInstant()
        ), clientId).stream().findFirst().orElse(new ClientMetadata(
                true, null, PROTECTED_CLIENTS.contains(clientId), null
        ));
    }

    private void upsertMetadata(String clientId, boolean enabled, String description, boolean isProtected, String actor) {
        String cleanDesc = description == null || description.isBlank() ? null : description.trim();
        if (cleanDesc != null && cleanDesc.length() > 500) {
            cleanDesc = cleanDesc.substring(0, 500);
        }
        String safeActor = actor == null || actor.isBlank() ? "system" : actor;
        jdbc.update("""
                insert into iam_oauth2_client_metadata (client_id, enabled, description, is_protected, updated_at, updated_by)
                values (?, ?, ?, ?, ?, ?)
                on conflict (client_id) do update set
                    enabled = excluded.enabled,
                    description = excluded.description,
                    is_protected = excluded.is_protected,
                    updated_at = excluded.updated_at,
                    updated_by = excluded.updated_by
                """, clientId, enabled, cleanDesc, isProtected, Timestamp.from(Instant.now()), safeActor);
    }

    private static Set<String> normalizeAndValidateAuthMethods(List<String> input) {
        if (input == null || input.isEmpty()) {
            throw new IllegalArgumentException("At least one client authentication method is required");
        }
        Set<String> result = new LinkedHashSet<>();
        for (String raw : input) {
            if (raw == null || raw.isBlank()) continue;
            String value = raw.trim().toLowerCase(Locale.ROOT);
            if (!SUPPORTED_AUTH_METHODS.contains(value)) {
                throw new IllegalArgumentException("Unsupported authentication method: " + value);
            }
            result.add(value);
        }
        if (result.isEmpty()) {
            throw new IllegalArgumentException("At least one client authentication method is required");
        }
        if (result.contains("none") && result.size() > 1) {
            throw new IllegalArgumentException("Public authentication method 'none' cannot be combined with secret methods");
        }
        return result;
    }

    private static Set<String> normalizeAndValidateGrants(List<String> input) {
        if (input == null || input.isEmpty()) {
            throw new IllegalArgumentException("At least one grant type is required");
        }
        Set<String> result = new LinkedHashSet<>();
        for (String raw : input) {
            if (raw == null || raw.isBlank()) continue;
            String value = raw.trim().toLowerCase(Locale.ROOT);
            if (!SUPPORTED_GRANTS.contains(value)) {
                throw new IllegalArgumentException("Unsupported grant type: " + value);
            }
            result.add(value);
        }
        if (result.isEmpty()) {
            throw new IllegalArgumentException("At least one grant type is required");
        }
        return result;
    }

    private static Set<String> normalizeAndValidateUris(List<String> input, String label) {
        if (input == null || input.isEmpty()) return new LinkedHashSet<>();
        Set<String> result = new LinkedHashSet<>();
        for (String raw : input) {
            if (raw == null || raw.isBlank()) continue;
            String uriStr = raw.trim();
            if (uriStr.contains("*")) {
                throw new IllegalArgumentException(label + " cannot contain wildcards: " + uriStr);
            }
            try {
                URI uri = URI.create(uriStr);
                String scheme = uri.getScheme();
                if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                    throw new IllegalArgumentException(label + " must use http or https: " + uriStr);
                }
                if (uri.getHost() == null || uri.getHost().isBlank()) {
                    throw new IllegalArgumentException(label + " must include a host: " + uriStr);
                }
                if (uri.getFragment() != null) {
                    throw new IllegalArgumentException(label + " cannot include a fragment: " + uriStr);
                }
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Invalid " + label + ": " + uriStr);
            }
            result.add(uriStr);
        }
        return result;
    }

    private static Set<String> normalizeScopes(List<String> input) {
        if (input == null || input.isEmpty()) {
            throw new IllegalArgumentException("At least one scope is required");
        }
        Set<String> result = new LinkedHashSet<>();
        for (String raw : input) {
            if (raw == null || raw.isBlank()) continue;
            String scope = raw.trim();
            if (!scope.matches("^[a-zA-Z0-9._:-]{1,64}$")) {
                throw new IllegalArgumentException("Invalid scope: " + scope);
            }
            result.add(scope);
        }
        if (result.isEmpty()) {
            throw new IllegalArgumentException("At least one scope is required");
        }
        return result;
    }

    private static void validateConsistency(
            Set<String> authMethods,
            Set<String> grants,
            Set<String> redirectUris,
            boolean requireSecret,
            String secret
    ) {
        boolean isPublic = authMethods.equals(Set.of("none"));
        if (grants.contains("authorization_code") && redirectUris.isEmpty()) {
            throw new IllegalArgumentException("Redirect URI is required for authorization_code grant");
        }
        if (isPublic && grants.contains("client_credentials")) {
            throw new IllegalArgumentException("Public clients cannot use client_credentials grant");
        }
        if (!isPublic && requireSecret && (secret == null || secret.trim().length() < 12)) {
            throw new IllegalArgumentException("Confidential clients require a secret of at least 12 characters");
        }
    }

    private static long clampTtl(Long value, long defaultValue, long min, long max) {
        if (value == null) return defaultValue;
        if (value < min || value > max) {
            throw new IllegalArgumentException("Token TTL must be between " + min + " and " + max + " seconds");
        }
        return value;
    }

    private static String generateSecret() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required");
        }
        return value.trim();
    }

    private record ClientMetadata(boolean enabled, String description, boolean protectedClient, Instant updatedAt) {}
}
