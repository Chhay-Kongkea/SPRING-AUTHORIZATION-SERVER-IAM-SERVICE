package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;
import kh.edu.istad.iam.domain.result.SecuritySessionResult;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ListSecuritySessionsUseCase {

    private final SecuritySessionRepository sessions;

    public ListSecuritySessionsUseCase(SecuritySessionRepository sessions) {
        this.sessions = Objects.requireNonNull(sessions);
    }

    public List<SecuritySessionResult> execute(UUID userId, UUID currentSessionId) {
        return sessions.findActiveByUserId(userId, currentSessionId);
    }
}
