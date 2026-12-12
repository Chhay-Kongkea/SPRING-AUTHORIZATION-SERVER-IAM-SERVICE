package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.AccountActivityRepository;
import kh.edu.istad.iam.domain.result.AccountActivityResult;
import java.util.Objects;
import java.util.UUID;

public class RecordAccountActivityUseCase {
    private final AccountActivityRepository repository;
    public RecordAccountActivityUseCase(AccountActivityRepository repository) { this.repository = Objects.requireNonNull(repository); }
    public AccountActivityResult execute(UUID userId, String eventType, String description) {
        if (userId == null || eventType == null || eventType.isBlank() || description == null || description.isBlank()) throw new IllegalArgumentException("Activity details are required");
        return repository.save(userId, eventType.trim(), description.trim());
    }
}
