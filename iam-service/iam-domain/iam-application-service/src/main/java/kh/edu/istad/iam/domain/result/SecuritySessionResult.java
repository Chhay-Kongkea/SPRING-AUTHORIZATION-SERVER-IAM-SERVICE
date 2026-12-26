package kh.edu.istad.iam.domain.result;

import java.time.Instant;
import java.util.UUID;

public record SecuritySessionResult(
        UUID sessionId,
        UUID userId,
        String authorizationId,
        Instant createdAt,
        Instant lastActivityAt,
        Instant expiresAt,
        String ipAddress,
        String userAgent,
        boolean revoked,
        boolean current) {
}
