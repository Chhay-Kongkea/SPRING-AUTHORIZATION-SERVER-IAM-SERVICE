package kh.edu.istad.iam.persistence.adapter;

import kh.edu.istad.iam.domain.port.out.LoginHistoryRepository;
import kh.edu.istad.iam.domain.result.LoginAttemptResult;
import kh.edu.istad.iam.persistence.entity.LoginHistoryJpaEntity;
import kh.edu.istad.iam.persistence.repository.LoginHistoryJpaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.UUID;

@Component
public class LoginHistoryRepositoryAdapter implements LoginHistoryRepository {
    private final LoginHistoryJpaRepository repository;
    public LoginHistoryRepositoryAdapter(LoginHistoryJpaRepository repository) { this.repository = repository; }
    @Override public void save(UUID userId, LoginAttemptResult attempt) {
        var entity = new LoginHistoryJpaEntity(); entity.setUserUuid(userId); entity.setSuccessful(attempt.successful());
        entity.setOccurredAt(attempt.occurredAt()); entity.setIpAddress(attempt.ipAddress()); entity.setUserAgent(attempt.userAgent()); entity.setFailureReason(attempt.failureReason());
        repository.save(entity);
    }
    @Override public List<LoginAttemptResult> findByUserId(UUID userId, int limit) {
        return repository.findByUserUuidOrderByOccurredAtDesc(userId, PageRequest.of(0, limit)).stream()
                .map(e -> new LoginAttemptResult(e.isSuccessful(), e.getOccurredAt(), e.getIpAddress(), e.getUserAgent(), e.getFailureReason())).toList();
    }
}
