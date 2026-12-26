package kh.edu.istad.iam.rest.dto.response;

import kh.edu.istad.iam.domain.result.AuditLogResult;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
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
    public static AuditLogResponse from(AuditLogResult r) {
        return new AuditLogResponse(
                r.id(),
                r.actorId(),
                r.actorUsername(),
                r.action(),
                r.targetType(),
                r.targetId(),
                r.targetName(),
                r.outcome(),
                r.ipAddress(),
                r.userAgent(),
                r.metadata(),
                r.occurredAt()
        );
    }
}
