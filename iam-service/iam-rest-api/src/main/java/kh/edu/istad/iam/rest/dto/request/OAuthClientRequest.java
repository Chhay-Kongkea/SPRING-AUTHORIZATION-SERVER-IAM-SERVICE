package kh.edu.istad.iam.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record OAuthClientRequest(
        String clientId,
        @NotBlank @Size(max = 200) String clientName,
        @Size(max = 500) String description,
        String clientSecret,
        Boolean enabled,
        @NotEmpty List<String> authenticationMethods,
        @NotEmpty List<String> grantTypes,
        List<String> redirectUris,
        List<String> postLogoutRedirectUris,
        @NotEmpty List<String> scopes,
        Boolean requireProofKey,
        Boolean requireAuthorizationConsent,
        Long accessTokenTtlSeconds,
        Long refreshTokenTtlSeconds
) {
}
