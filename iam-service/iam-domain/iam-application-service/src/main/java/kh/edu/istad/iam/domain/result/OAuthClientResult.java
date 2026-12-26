package kh.edu.istad.iam.domain.result;

import java.time.Instant;
import java.util.List;

public record OAuthClientResult(
        String id,
        String clientId,
        String clientName,
        String description,
        boolean enabled,
        boolean protectedClient,
        boolean hasSecret,
        Instant clientSecretExpiresAt,
        List<String> authenticationMethods,
        List<String> grantTypes,
        List<String> redirectUris,
        List<String> postLogoutRedirectUris,
        List<String> scopes,
        boolean requireProofKey,
        boolean requireAuthorizationConsent,
        long accessTokenTtlSeconds,
        long refreshTokenTtlSeconds,
        Instant issuedAt,
        Instant updatedAt
) {
}
