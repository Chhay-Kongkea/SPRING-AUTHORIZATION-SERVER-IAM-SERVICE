package kh.edu.istad.iam.domain.command;

import java.util.Map;

public record RecordAuditLogCommand(
        String action,
        String targetType,
        String targetId,
        String targetName,
        String outcome,
        Map<String, Object> metadata
) {
}
