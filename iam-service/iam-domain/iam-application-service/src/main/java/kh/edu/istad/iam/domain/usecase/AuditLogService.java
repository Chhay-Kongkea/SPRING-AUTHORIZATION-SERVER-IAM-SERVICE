package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.command.PageQuery;
import kh.edu.istad.iam.domain.command.RecordAuditLogCommand;
import kh.edu.istad.iam.domain.port.out.AuditLogRepository;
import kh.edu.istad.iam.domain.port.out.CurrentActorProvider;
import kh.edu.istad.iam.domain.result.AuditLogResult;
import kh.edu.istad.iam.domain.result.PageResult;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class AuditLogService {
    private static final Set<String> SENSITIVE_KEY_FRAGMENTS = Set.of(
            "password", "secret", "token", "cookie", "authorization", "credential", "privatekey", "jwk"
    );

    private final AuditLogRepository repository;
    private final CurrentActorProvider actorProvider;

    public AuditLogService(AuditLogRepository repository, CurrentActorProvider actorProvider) {
        this.repository = repository;
        this.actorProvider = actorProvider;
    }

    public void record(RecordAuditLogCommand command, String ipAddress, String userAgent) {
        String actorId = actorProvider.getCurrentActor();
        String actorUsername = actorProvider.getCurrentActorUsername();
        String outcome = command.outcome() == null || command.outcome().isBlank()
                ? "SUCCESS"
                : command.outcome().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("SUCCESS", "FAILURE", "DENIED").contains(outcome)) {
            outcome = "SUCCESS";
        }

        String metadataJson = toSafeJson(command.metadata());
        repository.save(new AuditLogResult(
                UUID.randomUUID(),
                actorId,
                actorUsername,
                command.action(),
                command.targetType(),
                command.targetId(),
                command.targetName(),
                outcome,
                truncate(ipAddress, 64),
                truncate(userAgent, 500),
                metadataJson,
                Instant.now()
        ));
    }

    public PageResult<AuditLogResult> search(
            String action,
            String targetType,
            String targetId,
            String actor,
            String outcome,
            String search,
            Instant from,
            Instant to,
            PageQuery pageQuery
    ) {
        return repository.search(action, targetType, targetId, actor, outcome, search, from, to, pageQuery);
    }

    private String toSafeJson(Map<String, Object> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return null;
        }
        Map<String, Object> sanitized = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : metadata.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) {
                continue;
            }
            String normalizedKey = entry.getKey().toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
            if (SENSITIVE_KEY_FRAGMENTS.stream().anyMatch(normalizedKey::contains)) {
                sanitized.put(entry.getKey(), "[REDACTED]");
            } else {
                sanitized.put(entry.getKey(), entry.getValue());
            }
        }
        if (sanitized.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : sanitized.entrySet()) {
            if (!first) sb.append(',');
            first = false;
            sb.append('"').append(escapeJson(entry.getKey())).append("\":");
            Object val = entry.getValue();
            if (val instanceof Number || val instanceof Boolean) {
                sb.append(val);
            } else {
                sb.append('"').append(escapeJson(String.valueOf(val))).append('"');
            }
        }
        return sb.append('}').toString();
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
