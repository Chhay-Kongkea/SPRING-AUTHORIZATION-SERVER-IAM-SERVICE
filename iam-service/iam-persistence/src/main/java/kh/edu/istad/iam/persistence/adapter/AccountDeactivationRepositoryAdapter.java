package kh.edu.istad.iam.persistence.adapter;

import kh.edu.istad.iam.domain.port.out.AccountDeactivationRepository;
import kh.edu.istad.iam.domain.result.AccountDeactivationResult;
import kh.edu.istad.iam.persistence.entity.AccountDeactivationJpaEntity;
import kh.edu.istad.iam.persistence.repository.AccountDeactivationJpaRepository;
import org.springframework.stereotype.Component;
import java.util.Optional;
import java.util.UUID;

@Component
public class AccountDeactivationRepositoryAdapter implements AccountDeactivationRepository {
    private final AccountDeactivationJpaRepository repository;
    public AccountDeactivationRepositoryAdapter(AccountDeactivationJpaRepository repository) { this.repository = repository; }
    @Override public AccountDeactivationResult save(UUID userId, String reason) {
        var entity = repository.findByUserUuid(userId).orElseGet(AccountDeactivationJpaEntity::new);
        entity.setUserUuid(userId); entity.setStatus("DEACTIVATED"); entity.setReason(reason);
        var saved = repository.save(entity);
        return map(saved);
    }
    @Override public Optional<AccountDeactivationResult> findByUserId(UUID userId) { return repository.findByUserUuid(userId).map(this::map); }
    private AccountDeactivationResult map(AccountDeactivationJpaEntity e) { return new AccountDeactivationResult(e.getUuid(), e.getStatus(), e.getReason(), e.getRequestedAt()); }
}
