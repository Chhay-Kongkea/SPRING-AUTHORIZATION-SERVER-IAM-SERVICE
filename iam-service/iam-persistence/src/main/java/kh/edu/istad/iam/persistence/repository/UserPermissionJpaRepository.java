
package kh.edu.istad.iam.persistence.repository;

import kh.edu.istad.iam.persistence.entity.UserPermissionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface UserPermissionJpaRepository
        extends JpaRepository<UserPermissionJpaEntity, Long> {

    List<UserPermissionJpaEntity> findAllByUser_IdOrderByAssignedAtAsc(Long userId);

    @Query("""
            select count(up) from UserPermissionJpaEntity up
             where up.permission.uuid = :permissionUuid
               and up.revokedAt is null
               and up.user.deleted = false
               and (up.expiresAt is null or up.expiresAt > CURRENT_TIMESTAMP)
            """)
    long countActiveByPermissionUuid(@Param("permissionUuid") UUID permissionUuid);
}
