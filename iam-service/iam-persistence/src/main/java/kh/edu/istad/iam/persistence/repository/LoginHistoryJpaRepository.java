package kh.edu.istad.iam.persistence.repository;

import kh.edu.istad.iam.persistence.entity.LoginHistoryJpaEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface LoginHistoryJpaRepository extends JpaRepository<LoginHistoryJpaEntity, Long> {
    List<LoginHistoryJpaEntity> findByUserUuidOrderByOccurredAtDesc(UUID userUuid, PageRequest page);

    @Query("""
            select l from LoginHistoryJpaEntity l
             where l.userUuid = :userUuid
               and (:successful is null or l.successful = :successful)
               and (:search is null or lower(coalesce(l.ipAddress, '')) like lower(concat('%', :search, '%'))
                    or lower(coalesce(l.userAgent, '')) like lower(concat('%', :search, '%'))
                    or lower(coalesce(l.failureReason, '')) like lower(concat('%', :search, '%')))
               and (:from is null or l.occurredAt >= :from)
               and (:to is null or l.occurredAt <= :to)
            """)
    Page<LoginHistoryJpaEntity> search(
            @Param("userUuid") UUID userUuid,
            @Param("successful") Boolean successful,
            @Param("search") String search,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable
    );
}
