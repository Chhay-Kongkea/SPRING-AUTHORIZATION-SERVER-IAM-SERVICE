package kh.edu.istad.iam.rest.dto.response;

import java.time.Instant;
import java.util.UUID;

public record SecuritySessionResponse(
        UUID sessionId,
        Instant createdAt,
        Instant lastActivityAt,
        Instant expiresAt,
        String ipAddress,
        String userAgent,
        boolean current) {
}
