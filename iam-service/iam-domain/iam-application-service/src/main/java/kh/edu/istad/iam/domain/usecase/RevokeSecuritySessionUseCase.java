package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class RevokeSecuritySessionUseCase {

    private final SecuritySessionRepository sessions;

    public RevokeSecuritySessionUseCase(SecuritySessionRepository sessions) {
        this.sessions = Objects.requireNonNull(sessions);
    }

    public void execute(UUID userId, UUID sessionId) {
        sessions.revoke(sessionId, userId, Instant.now());
    }

    public void revokeAllExcept(UUID userId, UUID currentSessionId) {
        sessions.revokeAllExcept(userId, currentSessionId, Instant.now());
    }
}
