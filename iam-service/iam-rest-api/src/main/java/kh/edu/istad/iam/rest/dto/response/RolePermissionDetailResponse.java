package kh.edu.istad.iam.rest.dto.response;

import java.time.Instant;
import java.util.UUID;

public record RolePermissionDetailResponse(
        UUID uuid,
        String name,
        String resource,
        String action,
        String description,
        boolean active,
        Instant assignedAt,
        Instant expiresAt,
        String reason
) {
}
