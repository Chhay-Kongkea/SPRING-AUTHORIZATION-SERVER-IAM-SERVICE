package kh.edu.istad.iam;

import kh.edu.istad.iam.domain.port.out.LoginAttemptRepository;
import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;
import kh.edu.istad.iam.domain.result.LoginAttemptResult;
import kh.edu.istad.iam.domain.result.SecuritySessionResult;
import kh.edu.istad.iam.domain.usecase.ListLoginHistoryUseCase;
import kh.edu.istad.iam.domain.usecase.RevokeSecuritySessionUseCase;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecuritySessionUseCaseTest {

    @Test
    void revocationPassesTheAuthenticatedUserIdToTheRepository() {
        InMemorySessionRepository repository = new InMemorySessionRepository();
        RevokeSecuritySessionUseCase useCase = new RevokeSecuritySessionUseCase(repository);
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        useCase.execute(userId, sessionId);

        assertEquals(userId, repository.revokedUserId);
        assertEquals(sessionId, repository.revokedSessionId);
    }

    @Test
    void loginHistoryLimitsTheRequestedPageToOneHundredEntries() {
        RecordingLoginAttemptRepository repository = new RecordingLoginAttemptRepository();
        ListLoginHistoryUseCase useCase = new ListLoginHistoryUseCase(repository);

        useCase.execute(UUID.randomUUID(), 500);

        assertEquals(100, repository.limit);
    }

    private static final class InMemorySessionRepository implements SecuritySessionRepository {

        private UUID revokedUserId;
        private UUID revokedSessionId;

        @Override
        public void create(
                UUID sessionId,
                UUID userId,
                Instant createdAt,
                String ipAddress,
                String userAgent
        ) {
        }

        @Override
        public List<SecuritySessionResult> findActiveByUserId(
                UUID userId,
                UUID currentSessionId
        ) {
            return List.of();
        }

        @Override
        public boolean isActive(UUID sessionId, UUID userId) {
            return true;
        }

        @Override
        public void touch(UUID sessionId, Instant lastActivityAt) {
        }

        @Override
        public void revoke(UUID sessionId, UUID userId, Instant revokedAt) {
            revokedSessionId = sessionId;
            revokedUserId = userId;
        }

        @Override
        public void revokeAllExcept(UUID userId, UUID currentSessionId, Instant revokedAt) {
        }
    }

    private static final class RecordingLoginAttemptRepository
            implements LoginAttemptRepository {

        private int limit;

        @Override
        public void record(
                UUID userId,
                String username,
                boolean successful,
                Instant occurredAt,
                String ipAddress,
                String userAgent,
                String failureReason
        ) {
        }

        @Override
        public List<LoginAttemptResult> findByUserId(UUID userId, int limit) {
            this.limit = limit;
            return List.of();
        }
    }
}
