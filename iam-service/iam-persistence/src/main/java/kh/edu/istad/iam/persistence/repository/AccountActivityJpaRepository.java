package kh.edu.istad.iam.persistence.repository;
import kh.edu.istad.iam.persistence.entity.AccountActivityJpaEntity;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;
public interface AccountActivityJpaRepository extends JpaRepository<AccountActivityJpaEntity, Long> {
    List<AccountActivityJpaEntity> findByUserIdOrderByOccurredAtDesc(UUID userId, PageRequest page);
    List<AccountActivityJpaEntity> findByUserIdAndEventTypeOrderByOccurredAtDesc(UUID userId, String eventType, PageRequest page);
}
