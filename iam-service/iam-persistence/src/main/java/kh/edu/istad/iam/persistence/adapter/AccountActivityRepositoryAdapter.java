package kh.edu.istad.iam.persistence.adapter;
import kh.edu.istad.iam.domain.port.out.AccountActivityRepository;
import kh.edu.istad.iam.domain.result.AccountActivityResult;
import kh.edu.istad.iam.persistence.entity.AccountActivityJpaEntity;
import kh.edu.istad.iam.persistence.repository.AccountActivityJpaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
@Repository @Transactional
public class AccountActivityRepositoryAdapter implements AccountActivityRepository {
    private final AccountActivityJpaRepository repository;
    public AccountActivityRepositoryAdapter(AccountActivityJpaRepository repository) { this.repository = repository; }
    public AccountActivityResult save(UUID userId, String eventType, String description) { AccountActivityJpaEntity entity = new AccountActivityJpaEntity(); entity.setUserUuid(userId); entity.setEventType(eventType); entity.setDescription(description); entity.setOccurredAt(Instant.now()); return result(repository.save(entity)); }
    @Transactional(readOnly = true) public List<AccountActivityResult> findByUserId(UUID userId, int limit, int offset, String eventType) { int page = offset / limit; var rows = eventType == null || eventType.isBlank() ? repository.findByUserUuidOrderByOccurredAtDesc(userId, PageRequest.of(page, limit)) : repository.findByUserUuidAndEventTypeOrderByOccurredAtDesc(userId, eventType, PageRequest.of(page, limit)); return rows.stream().map(AccountActivityRepositoryAdapter::result).toList(); }
    private static AccountActivityResult result(AccountActivityJpaEntity entity) { return new AccountActivityResult(entity.getId(), entity.getEventType(), entity.getDescription(), entity.getOccurredAt()); }
}
