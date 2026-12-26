
package kh.edu.istad.iam.persistence.repository;

import kh.edu.istad.iam.persistence.entity.PermissionJpaEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PermissionJpaRepository
        extends JpaRepository<PermissionJpaEntity, Long> {

    Optional<PermissionJpaEntity> findByUuidAndDeletedFalse(UUID uuid);

    @Query("select p from PermissionJpaEntity p where p.uuid = :uuid")
    Optional<PermissionJpaEntity> findByUuidIncludingDeleted(@Param("uuid") UUID uuid);

    Optional<PermissionJpaEntity> findByNameAndDeletedFalse(String name);

    boolean existsByNameAndDeletedFalse(String name);

    org.springframework.data.domain.Page<PermissionJpaEntity> findAllByDeletedFalse(
            org.springframework.data.domain.Pageable pageable);

    @Query("""
            select p from PermissionJpaEntity p where p.deleted = false
            and (:search is null or lower(p.name) like lower(concat('%', :search, '%'))
                 or lower(p.resource) like lower(concat('%', :search, '%'))
                 or lower(p.action) like lower(concat('%', :search, '%'))
                 or lower(coalesce(p.description, '')) like lower(concat('%', :search, '%')))
            and (:active is null or p.active = :active)
            """)
    org.springframework.data.domain.Page<PermissionJpaEntity> search(
            @Param("search") String search,
            @Param("active") Boolean active,
            org.springframework.data.domain.Pageable pageable);

}
