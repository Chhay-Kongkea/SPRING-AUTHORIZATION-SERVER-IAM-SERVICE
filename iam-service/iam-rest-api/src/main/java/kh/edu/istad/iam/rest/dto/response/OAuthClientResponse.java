package kh.edu.istad.iam.rest.dto.response;

import kh.edu.istad.iam.domain.result.OAuthClientResult;

import java.time.Instant;
import java.util.List;

public record OAuthClientResponse(
        String id,
        String clientId,
        String clientName,
        String description,
        boolean enabled,
        boolean protectedClient,
        boolean hasSecret,
        Instant clientSecretExpiresAt,
        String authenticationMethod,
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
    public static OAuthClientResponse from(OAuthClientResult r) {
        String primaryAuth = r.authenticationMethods().isEmpty() ? "none" : r.authenticationMethods().get(0);
        return new OAuthClientResponse(
                r.id(),
                r.clientId(),
                r.clientName(),
                r.description(),
                r.enabled(),
                r.protectedClient(),
                r.hasSecret(),
                r.clientSecretExpiresAt(),
                primaryAuth,
                r.authenticationMethods(),
                r.grantTypes(),
                r.redirectUris(),
                r.postLogoutRedirectUris(),
                r.scopes(),
                r.requireProofKey(),
                r.requireAuthorizationConsent(),
                r.accessTokenTtlSeconds(),
                r.refreshTokenTtlSeconds(),
                r.issuedAt(),
                r.updatedAt()
        );
    }
}
