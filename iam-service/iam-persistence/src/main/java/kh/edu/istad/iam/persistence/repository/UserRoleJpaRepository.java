
package kh.edu.istad.iam.persistence.repository;

import kh.edu.istad.iam.persistence.entity.UserRoleJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface UserRoleJpaRepository
        extends JpaRepository<UserRoleJpaEntity, Long> {

    List<UserRoleJpaEntity> findAllByUser_IdOrderByAssignedAtAsc(Long userId);

    @Query("""
            select count(distinct ur.user.id) from UserRoleJpaEntity ur
             where ur.role.uuid = :roleUuid
               and ur.revokedAt is null
               and ur.user.deleted = false
               and (ur.expiresAt is null or ur.expiresAt > CURRENT_TIMESTAMP)
            """)
    long countActiveUsersByRoleUuid(@Param("roleUuid") UUID roleUuid);

    @Query("""
            select ur from UserRoleJpaEntity ur
              join fetch ur.role r
              join fetch ur.user u
             where u.uuid in :userUuids
               and ur.revokedAt is null
               and r.deleted = false
               and r.active = true
               and (ur.expiresAt is null or ur.expiresAt > CURRENT_TIMESTAMP)
            """)
    List<UserRoleJpaEntity> findActiveAssignmentsByUserUuids(@Param("userUuids") Collection<UUID> userUuids);
}
