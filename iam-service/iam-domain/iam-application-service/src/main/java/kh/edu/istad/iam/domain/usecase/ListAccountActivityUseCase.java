package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.AccountActivityRepository;
import kh.edu.istad.iam.domain.result.AccountActivityResult;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ListAccountActivityUseCase {
    private final AccountActivityRepository repository;
    public ListAccountActivityUseCase(AccountActivityRepository repository) { this.repository = Objects.requireNonNull(repository); }
    public List<AccountActivityResult> execute(UUID userId, int limit, int offset, String eventType) {
        if (limit < 1 || limit > 100 || offset < 0) throw new IllegalArgumentException("Invalid activity pagination");
        return repository.findByUserId(userId, limit, offset, eventType);
    }
}
