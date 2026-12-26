package kh.edu.istad.iam.domain.port.out;

import kh.edu.istad.iam.domain.command.PageQuery;
import kh.edu.istad.iam.domain.result.AuditLogResult;
import kh.edu.istad.iam.domain.result.PageResult;

import java.time.Instant;

public interface AuditLogRepository {
    void save(AuditLogResult record);

    PageResult<AuditLogResult> search(
            String action,
            String targetType,
            String targetId,
            String actor,
            String outcome,
            String search,
            Instant from,
            Instant to,
            PageQuery pageQuery
    );
}
