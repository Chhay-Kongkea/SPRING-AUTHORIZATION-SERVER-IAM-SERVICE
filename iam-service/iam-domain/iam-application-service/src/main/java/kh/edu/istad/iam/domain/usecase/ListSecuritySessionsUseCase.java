package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;
import kh.edu.istad.iam.domain.result.SecuritySessionResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class ListSecuritySessionsUseCase {
    private final SecuritySessionRepository sessions;

    public ListSecuritySessionsUseCase(SecuritySessionRepository sessions) {
        this.sessions = sessions;
    }

    public List<SecuritySessionResult> execute(UUID userId, UUID currentSessionId) {
        return sessions.findActiveByUserId(userId, Instant.now(), currentSessionId);
    }
}
