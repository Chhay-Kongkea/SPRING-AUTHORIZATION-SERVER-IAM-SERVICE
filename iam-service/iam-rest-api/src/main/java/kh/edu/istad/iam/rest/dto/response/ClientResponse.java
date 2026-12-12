package kh.edu.istad.iam.rest.dto.response;

import java.util.List;

public record ClientResponse(
        String id,
        String clientId,
        String clientName,
        List<String> redirectUris,
        List<String> postLogoutRedirectUris,
        List<String> grantTypes,
        List<String> scopes,
        String authenticationMethod
) {
}
