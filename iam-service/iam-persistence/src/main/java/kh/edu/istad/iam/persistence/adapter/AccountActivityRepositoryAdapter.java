package kh.edu.istad.iam.persistence.adapter;

import kh.edu.istad.iam.domain.port.out.AccountActivityRepository;
import kh.edu.istad.iam.domain.result.AccountActivityResult;
import kh.edu.istad.iam.persistence.entity.AccountActivityJpaEntity;
import kh.edu.istad.iam.persistence.repository.AccountActivityJpaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class AccountActivityRepositoryAdapter implements AccountActivityRepository {
    private final AccountActivityJpaRepository repository;
    public AccountActivityRepositoryAdapter(AccountActivityJpaRepository repository) { this.repository = repository; }
    @Override public void save(UUID userId, String eventType, String description) {
        var entity = new AccountActivityJpaEntity(); entity.setUserId(userId); entity.setEventType(eventType); entity.setDescription(description); entity.setOccurredAt(Instant.now()); repository.save(entity);
    }
    @Override public List<AccountActivityResult> findByUserId(UUID userId, int limit, String eventType) {
        var page = PageRequest.of(0, limit);
        var rows = eventType == null || eventType.isBlank() ? repository.findByUserIdOrderByOccurredAtDesc(userId, page) : repository.findByUserIdAndEventTypeOrderByOccurredAtDesc(userId, eventType, page);
        return rows.stream().map(e -> new AccountActivityResult(e.getId(), e.getEventType(), e.getDescription(), e.getOccurredAt())).toList();
    }
}
