package kh.edu.istad.iam.domain.port.out;

import kh.edu.istad.iam.domain.result.LoginAttemptResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface LoginAttemptRepository {

    void record(
            UUID userId,
            String username,
            boolean successful,
            Instant occurredAt,
            String ipAddress,
            String userAgent,
            String failureReason
    );

    List<LoginAttemptResult> findByUserId(UUID userId, int limit);
}
