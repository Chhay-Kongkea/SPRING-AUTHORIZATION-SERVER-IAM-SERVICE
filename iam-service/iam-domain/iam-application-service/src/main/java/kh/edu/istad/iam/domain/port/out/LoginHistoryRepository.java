package kh.edu.istad.iam.domain.port.out;

import kh.edu.istad.iam.domain.result.LoginAttemptResult;
import java.util.List;
import java.util.UUID;

public interface LoginHistoryRepository {
    void save(UUID userId, LoginAttemptResult attempt);
    List<LoginAttemptResult> findByUserId(UUID userId, int limit);
}
