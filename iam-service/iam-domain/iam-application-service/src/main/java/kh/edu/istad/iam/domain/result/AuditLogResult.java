package kh.edu.istad.iam.domain.result;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResult(
        UUID id,
        String actorId,
        String actorUsername,
        String action,
        String targetType,
        String targetId,
        String targetName,
        String outcome,
        String ipAddress,
        String userAgent,
        String metadata,
        Instant occurredAt
) {
}
