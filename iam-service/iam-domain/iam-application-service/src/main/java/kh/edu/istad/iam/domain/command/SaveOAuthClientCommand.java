package kh.edu.istad.iam.domain.command;

import java.util.List;

public record SaveOAuthClientCommand(
        String clientId,
        String clientName,
        String description,
        String clientSecret,
        Boolean enabled,
        List<String> authenticationMethods,
        List<String> grantTypes,
        List<String> redirectUris,
        List<String> postLogoutRedirectUris,
        List<String> scopes,
        Boolean requireProofKey,
        Boolean requireAuthorizationConsent,
        Long accessTokenTtlSeconds,
        Long refreshTokenTtlSeconds
) {
}
