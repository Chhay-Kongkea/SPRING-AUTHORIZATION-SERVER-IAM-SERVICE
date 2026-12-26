package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.LoginHistoryRepository;
import kh.edu.istad.iam.domain.result.LoginAttemptResult;
import java.time.Instant;
import java.util.UUID;

public class RecordLoginHistoryUseCase {
    private final LoginHistoryRepository repository;
    public RecordLoginHistoryUseCase(LoginHistoryRepository repository) { this.repository = repository; }
    public void execute(UUID userId, boolean successful, String ipAddress, String userAgent, String failureReason) {
        repository.save(userId, new LoginAttemptResult(successful, Instant.now(), ipAddress, userAgent, failureReason));
    }
}
