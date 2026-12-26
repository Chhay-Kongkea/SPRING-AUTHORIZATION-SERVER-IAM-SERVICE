package kh.edu.istad.iam.rest.dto.response;

import java.time.Instant;
import java.util.UUID;

public record AdminSecuritySessionResponse(
        UUID sessionId,
        String status,
        Instant createdAt,
        Instant lastActivityAt,
        Instant expiresAt,
        String ipAddress,
        String userAgent
) {
}
