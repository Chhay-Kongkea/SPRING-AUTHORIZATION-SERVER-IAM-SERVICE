package kh.edu.istad.iam.persistence.repository;
import kh.edu.istad.iam.persistence.entity.AccountDeactivationJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;
public interface AccountDeactivationJpaRepository extends JpaRepository<AccountDeactivationJpaEntity, UUID> {
    Optional<AccountDeactivationJpaEntity> findFirstByUserUuidOrderByRequestedAtDesc(UUID userUuid);
    boolean existsByUserUuidAndStatus(UUID userUuid, String status);
}
