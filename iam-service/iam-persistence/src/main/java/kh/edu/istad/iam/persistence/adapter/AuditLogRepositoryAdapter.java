package kh.edu.istad.iam.persistence.adapter;

import kh.edu.istad.iam.domain.command.PageQuery;
import kh.edu.istad.iam.domain.port.out.AuditLogRepository;
import kh.edu.istad.iam.domain.result.AuditLogResult;
import kh.edu.istad.iam.domain.result.PageResult;
import kh.edu.istad.iam.persistence.entity.AuditLogJpaEntity;
import kh.edu.istad.iam.persistence.repository.AuditLogJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Repository
@Transactional
public class AuditLogRepositoryAdapter implements AuditLogRepository {
    private static final Set<String> ALLOWED_SORTS = Set.of("occurredAt", "action", "targetType", "outcome");

    private final AuditLogJpaRepository repository;

    public AuditLogRepositoryAdapter(AuditLogJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(AuditLogResult record) {
        AuditLogJpaEntity entity = new AuditLogJpaEntity();
        entity.setId(record.id());
        entity.setActorId(record.actorId());
        entity.setActorUsername(record.actorUsername());
        entity.setAction(record.action());
        entity.setTargetType(record.targetType());
        entity.setTargetId(record.targetId());
        entity.setTargetName(record.targetName());
        entity.setOutcome(record.outcome());
        entity.setIpAddress(record.ipAddress());
        entity.setUserAgent(record.userAgent());
        entity.setMetadata(record.metadata());
        entity.setOccurredAt(record.occurredAt());
        repository.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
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
        String sortBy = ALLOWED_SORTS.contains(pageQuery.sortBy()) ? pageQuery.sortBy() : "occurredAt";
        Sort.Direction direction = pageQuery.direction() == PageQuery.SortDirection.ASC
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        PageRequest pageable = PageRequest.of(pageQuery.page(), pageQuery.size(), Sort.by(direction, sortBy));

        Page<AuditLogJpaEntity> page = repository.search(
                blankToNull(action),
                blankToNull(targetType),
                blankToNull(targetId),
                blankToNull(actor),
                blankToNull(outcome),
                blankToNull(search),
                from,
                to,
                pageable
        );

        List<AuditLogResult> content = page.getContent().stream()
                .map(e -> new AuditLogResult(
                        e.getId(),
                        e.getActorId(),
                        e.getActorUsername(),
                        e.getAction(),
                        e.getTargetType(),
                        e.getTargetId(),
                        e.getTargetName(),
                        e.getOutcome(),
                        e.getIpAddress(),
                        e.getUserAgent(),
                        e.getMetadata(),
                        e.getOccurredAt()
                ))
                .toList();

        return new PageResult<>(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
