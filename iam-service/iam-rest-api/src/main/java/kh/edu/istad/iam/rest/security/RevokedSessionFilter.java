package kh.edu.istad.iam.rest.security;

import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;
import kh.edu.istad.iam.domain.port.out.UserRepository;
import kh.edu.istad.iam.domain.valueobject.UserId;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

public class RevokedSessionFilter extends OncePerRequestFilter {
    private final SecuritySessionRepository sessions;
    private final UserRepository users;

    public RevokedSessionFilter(SecuritySessionRepository sessions, UserRepository users) {
        this.sessions = sessions;
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            var jwt = jwtAuthentication.getToken();
            UUID sessionId;
            UUID userId;
            try {
                sessionId = UUID.fromString(jwt.getClaimAsString("sid"));
                userId = UUID.fromString(jwt.getSubject());
            } catch (RuntimeException exception) {
                reject(response);
                return;
            }

            boolean invalid = !sessions.isActive(sessionId, Instant.now())
                    || users.findById(new UserId(userId)).map(user ->
                    user.isDeleted() || !user.isEnabled() || !user.isAccountNonLocked() || !user.isAccountNonExpired()
            ).orElse(true);
            if (invalid) {
                SecurityContextHolder.clearContext();
                reject(response);
                return;
            }
            sessions.touch(sessionId, Instant.now());
        }
        filterChain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/problem+json");
        response.getWriter().write("{\"title\":\"Unauthorized\",\"detail\":\"The security session is revoked or expired\"}");
    }
}
