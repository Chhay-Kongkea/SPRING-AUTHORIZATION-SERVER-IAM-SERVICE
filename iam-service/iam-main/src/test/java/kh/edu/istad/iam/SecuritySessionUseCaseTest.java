package kh.edu.istad.iam;

import kh.edu.istad.iam.domain.port.out.AuthorizationGrantRevoker;
import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;
import kh.edu.istad.iam.domain.result.SecuritySessionResult;
import kh.edu.istad.iam.domain.usecase.RevokeSecuritySessionUseCase;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import kh.edu.istad.iam.domain.exception.ForbiddenDomainException;
import static org.mockito.Mockito.*;

class SecuritySessionUseCaseTest {
    @Test
    void cannotRevokeAnotherUsersSession() {
        var sessions = mock(SecuritySessionRepository.class);
        var grants = mock(AuthorizationGrantRevoker.class);
        var sessionId = UUID.randomUUID();
        when(sessions.findById(sessionId)).thenReturn(java.util.Optional.of(session(sessionId, UUID.randomUUID(), "grant-1")));

        assertThrows(ForbiddenDomainException.class,
                () -> new RevokeSecuritySessionUseCase(sessions, grants).execute(UUID.randomUUID(), sessionId));
        verify(sessions, never()).revoke(any(), any());
        verifyNoInteractions(grants);
    }

    @Test
    void revokesOtherSessionsButKeepsCurrentSession() {
        var sessions = mock(SecuritySessionRepository.class);
        var grants = mock(AuthorizationGrantRevoker.class);
        var userId = UUID.randomUUID();
        var current = UUID.randomUUID();
        var other = UUID.randomUUID();
        when(sessions.findActiveByUserId(eq(userId), any(), eq(current)))
                .thenReturn(List.of(session(current, userId, "current-grant"), session(other, userId, "other-grant")));

        new RevokeSecuritySessionUseCase(sessions, grants).revokeOthers(userId, current);

        verify(sessions).revoke(eq(other), any());
        verify(sessions, never()).revoke(eq(current), any());
        verify(grants).revoke("other-grant");
        verify(grants, never()).revoke("current-grant");
    }

    private SecuritySessionResult session(UUID id, UUID userId, String grant) {
        Instant now = Instant.now();
        return new SecuritySessionResult(id, userId, grant, now, now, now.plusSeconds(300),
                "127.0.0.1", "test", false, false);
    }
}
