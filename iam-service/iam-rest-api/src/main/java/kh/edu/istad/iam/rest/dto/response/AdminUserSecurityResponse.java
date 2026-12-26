package kh.edu.istad.iam.rest.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record AdminUserSecurityResponse(
        UUID userUuid,
        String username,
        String email,
        boolean emailVerified,
        boolean enabled,
        boolean locked,
        boolean accountExpired,
        boolean credentialsExpired,
        int failedLoginAttempts,
        Instant lastLoginAt,
        Instant passwordChangedAt,
        int activeSessionCount,
        int linkedIdentityCount,
        List<String> linkedProviders,
        DeactivationSummary deactivationRequest
) {
    public record DeactivationSummary(String status, String reason, Instant requestedAt) {}
}
