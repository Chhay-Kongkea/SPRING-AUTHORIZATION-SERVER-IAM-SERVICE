package kh.edu.istad.iam.persistence.repository;
import kh.edu.istad.iam.persistence.entity.AccountActivityJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;
public interface AccountActivityJpaRepository extends JpaRepository<AccountActivityJpaEntity, UUID> {
    List<AccountActivityJpaEntity> findByUserUuidAndEventTypeOrderByOccurredAtDesc(UUID userUuid, String eventType, org.springframework.data.domain.Pageable pageable);
    List<AccountActivityJpaEntity> findByUserUuidOrderByOccurredAtDesc(UUID userUuid, org.springframework.data.domain.Pageable pageable);
}
