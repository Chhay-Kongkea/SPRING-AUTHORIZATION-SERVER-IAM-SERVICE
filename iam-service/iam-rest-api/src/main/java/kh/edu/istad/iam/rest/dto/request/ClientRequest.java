package kh.edu.istad.iam.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ClientRequest(
        @NotBlank String clientId,
        @NotBlank String clientName,
        String clientSecret,
        @NotEmpty List<String> redirectUris,
        List<String> postLogoutRedirectUris,
        @NotEmpty List<String> grantTypes,
        @NotEmpty List<String> scopes,
        String authenticationMethod
) {
}
