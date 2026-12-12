package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.LoginAttemptRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class RecordLoginHistoryUseCase {

    private final LoginAttemptRepository loginAttempts;

    public RecordLoginHistoryUseCase(LoginAttemptRepository loginAttempts) {
        this.loginAttempts = Objects.requireNonNull(loginAttempts);
    }

    public void execute(
            UUID userId,
            String username,
            boolean successful,
            String ipAddress,
            String userAgent,
            String failureReason
    ) {
        loginAttempts.record(
                userId,
                username,
                successful,
                Instant.now(),
                ipAddress,
                userAgent,
                failureReason
        );
    }
}
