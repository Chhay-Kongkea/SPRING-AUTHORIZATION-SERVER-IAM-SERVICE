package kh.edu.istad.iam.persistence.repository;

import kh.edu.istad.iam.persistence.entity.AuditLogJpaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface AuditLogJpaRepository extends JpaRepository<AuditLogJpaEntity, UUID> {
    @Query("""
            select a from AuditLogJpaEntity a
             where (:action is null or upper(a.action) = upper(:action))
               and (:targetType is null or upper(a.targetType) = upper(:targetType))
               and (:targetId is null or a.targetId = :targetId)
               and (:actor is null or lower(a.actorId) like lower(concat('%', :actor, '%'))
                    or lower(coalesce(a.actorUsername, '')) like lower(concat('%', :actor, '%')))
               and (:outcome is null or upper(a.outcome) = upper(:outcome))
               and (:search is null or lower(a.action) like lower(concat('%', :search, '%'))
                    or lower(coalesce(a.targetName, '')) like lower(concat('%', :search, '%'))
                    or lower(coalesce(a.actorUsername, '')) like lower(concat('%', :search, '%'))
                    or lower(coalesce(a.metadata, '')) like lower(concat('%', :search, '%')))
               and (:from is null or a.occurredAt >= :from)
               and (:to is null or a.occurredAt <= :to)
            """)
    Page<AuditLogJpaEntity> search(
            @Param("action") String action,
            @Param("targetType") String targetType,
            @Param("targetId") String targetId,
            @Param("actor") String actor,
            @Param("outcome") String outcome,
            @Param("search") String search,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable
    );
}
