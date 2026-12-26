package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.LoginHistoryRepository;
import kh.edu.istad.iam.domain.result.LoginAttemptResult;
import java.util.List;
import java.util.UUID;

public class ListLoginHistoryUseCase {
    private final LoginHistoryRepository repository;
    public ListLoginHistoryUseCase(LoginHistoryRepository repository) { this.repository = repository; }
    public List<LoginAttemptResult> execute(UUID userId, int limit) {
        return repository.findByUserId(userId, Math.max(1, Math.min(limit, 100)));
    }
}
