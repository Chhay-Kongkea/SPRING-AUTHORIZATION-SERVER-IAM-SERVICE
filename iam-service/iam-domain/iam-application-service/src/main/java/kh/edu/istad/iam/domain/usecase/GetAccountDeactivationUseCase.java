package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.AccountDeactivationRepository;
import kh.edu.istad.iam.domain.result.AccountDeactivationResult;
import java.util.Optional;
import java.util.UUID;

public class GetAccountDeactivationUseCase {
    private final AccountDeactivationRepository repository;
    public GetAccountDeactivationUseCase(AccountDeactivationRepository repository) { this.repository = repository; }
    public Optional<AccountDeactivationResult> execute(UUID userId) { return repository.findByUserId(userId); }
}
