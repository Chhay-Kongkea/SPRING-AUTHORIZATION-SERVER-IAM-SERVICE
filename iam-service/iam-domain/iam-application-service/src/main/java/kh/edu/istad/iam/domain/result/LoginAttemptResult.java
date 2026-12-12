package kh.edu.istad.iam.domain.result;

import java.time.Instant;

public record LoginAttemptResult(
        boolean successful,
        Instant occurredAt,
        String ipAddress,
        String userAgent,
        String failureReason
) {
}
