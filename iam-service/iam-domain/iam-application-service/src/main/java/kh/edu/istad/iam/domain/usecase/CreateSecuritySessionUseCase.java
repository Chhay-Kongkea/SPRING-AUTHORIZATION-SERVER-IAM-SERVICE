package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class CreateSecuritySessionUseCase {

    private final SecuritySessionRepository sessions;

    public CreateSecuritySessionUseCase(SecuritySessionRepository sessions) {
        this.sessions = Objects.requireNonNull(sessions);
    }

    public UUID execute(UUID userId, String ipAddress, String userAgent) {
        UUID sessionId = UUID.randomUUID();
        sessions.create(sessionId, userId, Instant.now(), ipAddress, userAgent);
        return sessionId;
    }
}
