package kh.edu.istad.iam.domain.port.out;

import kh.edu.istad.iam.domain.result.AccountActivityResult;
import java.util.List;
import java.util.UUID;

public interface AccountActivityRepository {
    AccountActivityResult save(UUID userId, String eventType, String description);
    List<AccountActivityResult> findByUserId(UUID userId, int limit, int offset, String eventType);
}
