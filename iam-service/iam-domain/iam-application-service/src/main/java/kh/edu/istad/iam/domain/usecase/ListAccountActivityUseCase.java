package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.AccountActivityRepository;
import kh.edu.istad.iam.domain.result.AccountActivityResult;
import java.util.List;
import java.util.UUID;

public class ListAccountActivityUseCase {
    private final AccountActivityRepository repository;
    public ListAccountActivityUseCase(AccountActivityRepository repository) { this.repository = repository; }
    public List<AccountActivityResult> execute(UUID userId, int limit, String eventType) {
        return repository.findByUserId(userId, Math.max(1, Math.min(limit, 100)), eventType);
    }
}
