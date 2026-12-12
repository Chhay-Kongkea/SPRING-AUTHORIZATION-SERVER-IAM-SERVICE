package kh.edu.istad.iam.rest.dto.response;

import java.util.Map;

public record TokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        String scope,
        Map<String, Object> user,
        String redirectUri
) {
}
