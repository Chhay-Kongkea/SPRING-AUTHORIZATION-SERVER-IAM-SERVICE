package kh.edu.istad.iam.domain.port.out;

import kh.edu.istad.iam.domain.result.AccountDeactivationResult;
import java.util.UUID;

public interface AccountDeactivationRepository {
    AccountDeactivationResult request(UUID userId, String reason);
    AccountDeactivationResult findLatest(UUID userId);
}
