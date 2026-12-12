package kh.edu.istad.iam.domain.result;

import java.time.Instant;
import java.util.UUID;

public record SecuritySessionResult(
        UUID sessionId,
        UUID userId,
        Instant createdAt,
        Instant lastActivityAt,
        String ipAddress,
        String userAgent,
        boolean current
) {
}
