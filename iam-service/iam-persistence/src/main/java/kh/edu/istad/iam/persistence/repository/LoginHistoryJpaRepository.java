package kh.edu.istad.iam.persistence.repository;
import kh.edu.istad.iam.persistence.entity.LoginHistoryJpaEntity;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;
public interface LoginHistoryJpaRepository extends JpaRepository<LoginHistoryJpaEntity, Long> {
    List<LoginHistoryJpaEntity> findByUserUuidOrderByOccurredAtDesc(UUID userUuid, PageRequest page);
}
