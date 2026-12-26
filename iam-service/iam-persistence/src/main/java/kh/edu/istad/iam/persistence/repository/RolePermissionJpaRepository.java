
package kh.edu.istad.iam.persistence.repository;

import kh.edu.istad.iam.persistence.entity.RolePermissionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface RolePermissionJpaRepository
        extends JpaRepository<RolePermissionJpaEntity, Long> {

    List<RolePermissionJpaEntity>
    findAllByRole_IdOrderByAssignedAtAsc(Long roleId);

    @Query("""
            select count(rp) from RolePermissionJpaEntity rp
             where rp.permission.uuid = :permissionUuid
               and rp.revokedAt is null
               and rp.role.deleted = false
               and (rp.expiresAt is null or rp.expiresAt > CURRENT_TIMESTAMP)
            """)
    long countActiveByPermissionUuid(@Param("permissionUuid") UUID permissionUuid);
}
