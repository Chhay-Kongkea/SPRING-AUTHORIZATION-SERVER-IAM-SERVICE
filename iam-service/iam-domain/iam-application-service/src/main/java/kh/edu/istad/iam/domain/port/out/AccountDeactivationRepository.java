package kh.edu.istad.iam.domain.port.out;

import kh.edu.istad.iam.domain.result.AccountDeactivationResult;
import java.util.Optional;
import java.util.UUID;

public interface AccountDeactivationRepository {
    AccountDeactivationResult save(UUID userId, String reason);
    Optional<AccountDeactivationResult> findByUserId(UUID userId);
}
