package kh.edu.istad.iam.domain.port.out;

import kh.edu.istad.iam.domain.result.SecuritySessionResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SecuritySessionRepository {

    void create(
            UUID sessionId,
            UUID userId,
            Instant createdAt,
            String ipAddress,
            String userAgent
    );

    List<SecuritySessionResult> findActiveByUserId(UUID userId, UUID currentSessionId);

    boolean isActive(UUID sessionId, UUID userId);

    void touch(UUID sessionId, Instant lastActivityAt);

    void revoke(UUID sessionId, UUID userId, Instant revokedAt);

    void revokeAllExcept(UUID userId, UUID currentSessionId, Instant revokedAt);
}
