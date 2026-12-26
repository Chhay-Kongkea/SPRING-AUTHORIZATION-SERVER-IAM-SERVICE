package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.exception.ForbiddenDomainException;
import kh.edu.istad.iam.domain.port.out.AuthorizationGrantRevoker;
import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;
import kh.edu.istad.iam.domain.result.SecuritySessionResult;

import java.time.Instant;
import java.util.UUID;
import java.util.List;

public class RevokeSecuritySessionUseCase {
    private final SecuritySessionRepository sessions;
    private final AuthorizationGrantRevoker grants;

    public RevokeSecuritySessionUseCase(SecuritySessionRepository sessions, AuthorizationGrantRevoker grants) {
        this.sessions = sessions;
        this.grants = grants;
    }

    public void execute(UUID actorId, UUID sessionId) {
        SecuritySessionResult session = sessions.findById(sessionId)
                .orElseThrow(() -> new NotFoundDomainException("Security session not found"));
        if (!actorId.equals(session.userId())) {
            throw new ForbiddenDomainException("You cannot revoke another user's session");
        }
        sessions.revoke(sessionId, Instant.now());
        grants.revoke(session.authorizationId());
    }

    public void revokeOthers(UUID actorId, UUID currentSessionId) {
        List<SecuritySessionResult> active = sessions.findActiveByUserId(actorId, Instant.now(), currentSessionId);
        for (SecuritySessionResult session : active) {
            if (!session.sessionId().equals(currentSessionId)) {
                sessions.revoke(session.sessionId(), Instant.now());
                grants.revoke(session.authorizationId());
            }
        }
    }
}
