package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.AccountDeactivationRepository;
import kh.edu.istad.iam.domain.result.AccountDeactivationResult;
import java.util.Objects;
import java.util.UUID;

public class RequestAccountDeactivationUseCase {
    private final AccountDeactivationRepository repository;
    public RequestAccountDeactivationUseCase(AccountDeactivationRepository repository) { this.repository = Objects.requireNonNull(repository); }
    public AccountDeactivationResult execute(UUID userId, String reason) {
        if (userId == null) throw new IllegalArgumentException("User ID is required");
        if (reason != null && reason.length() > 500) throw new IllegalArgumentException("Reason must not exceed 500 characters");
        return repository.request(userId, reason == null || reason.isBlank() ? "Requested by account owner" : reason.trim());
    }
    public AccountDeactivationResult status(UUID userId) { return repository.findLatest(userId); }
}
