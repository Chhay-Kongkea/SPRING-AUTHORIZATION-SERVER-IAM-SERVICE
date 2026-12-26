package kh.edu.istad.iam.domain.port.out;

import kh.edu.istad.iam.domain.result.SecuritySessionResult;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SecuritySessionRepository {
    SecuritySessionResult createOrTouch(String authorizationId, UUID userId, Instant expiresAt,
                                        String ipAddress, String userAgent);

    List<SecuritySessionResult> findActiveByUserId(UUID userId, Instant now, UUID currentSessionId);

    default List<SecuritySessionResult> findAllByUserId(UUID userId, Instant now) {
        return findActiveByUserId(userId, now, null);
    }

    Optional<SecuritySessionResult> findById(UUID sessionId);

    void revoke(UUID sessionId, Instant revokedAt);

    void revokeOthers(UUID userId, UUID currentSessionId, Instant revokedAt);

    default int revokeAll(UUID userId, Instant revokedAt) {
        return 0;
    }

    boolean isActive(UUID sessionId, Instant now);

    void touch(UUID sessionId, Instant now);
}
