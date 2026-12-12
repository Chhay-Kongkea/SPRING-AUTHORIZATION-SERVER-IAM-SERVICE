package kh.edu.istad.iam.persistence.adapter;
import kh.edu.istad.iam.domain.port.out.AccountDeactivationRepository;
import kh.edu.istad.iam.domain.result.AccountDeactivationResult;
import kh.edu.istad.iam.persistence.entity.AccountDeactivationJpaEntity;
import kh.edu.istad.iam.persistence.repository.AccountDeactivationJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.UUID;
@Repository @Transactional
public class AccountDeactivationRepositoryAdapter implements AccountDeactivationRepository {
    private final AccountDeactivationJpaRepository repository;
    public AccountDeactivationRepositoryAdapter(AccountDeactivationJpaRepository repository) { this.repository = repository; }
    public AccountDeactivationResult request(UUID userId, String reason) { if (repository.existsByUserUuidAndStatus(userId, "REQUESTED")) throw new IllegalStateException("A deactivation request is already pending"); AccountDeactivationJpaEntity entity = new AccountDeactivationJpaEntity(); entity.setUserUuid(userId); entity.setStatus("REQUESTED"); entity.setReason(reason); entity.setRequestedAt(Instant.now()); return result(repository.save(entity)); }
    @Transactional(readOnly = true) public AccountDeactivationResult findLatest(UUID userId) { return repository.findFirstByUserUuidOrderByRequestedAtDesc(userId).map(AccountDeactivationRepositoryAdapter::result).orElse(null); }
    private static AccountDeactivationResult result(AccountDeactivationJpaEntity e) { return new AccountDeactivationResult(e.getId(), e.getStatus(), e.getReason(), e.getRequestedAt()); }
}
