package kh.edu.istad.iam;

import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;
import kh.edu.istad.iam.domain.port.out.UserRepository;
import kh.edu.istad.iam.rest.security.RevokedSessionFilter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class RevokedSessionFilterTest {
    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void rejectsBearerTokenAfterItsSessionIsRevoked() throws Exception {
        var sessions = mock(SecuritySessionRepository.class);
        var users = mock(UserRepository.class);
        var sessionId = UUID.randomUUID();
        var userId = UUID.randomUUID();
        when(sessions.isActive(eq(sessionId), any())).thenReturn(false);

        var jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(userId.toString())
                .claim("sid", sessionId.toString())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));

        var response = new MockHttpServletResponse();
        var chain = new MockFilterChain();
        new RevokedSessionFilter(sessions, users).doFilter(
                new MockHttpServletRequest(), response, chain);

        assertEquals(401, response.getStatus());
        verifyNoInteractions(users);
    }
}
