package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.LoginAttemptRepository;
import kh.edu.istad.iam.domain.result.LoginAttemptResult;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ListLoginHistoryUseCase {

    private final LoginAttemptRepository loginAttempts;

    public ListLoginHistoryUseCase(LoginAttemptRepository loginAttempts) {
        this.loginAttempts = Objects.requireNonNull(loginAttempts);
    }

    public List<LoginAttemptResult> execute(UUID userId, int limit) {
        int boundedLimit = Math.max(1, Math.min(limit, 100));
        return loginAttempts.findByUserId(userId, boundedLimit);
    }
}
