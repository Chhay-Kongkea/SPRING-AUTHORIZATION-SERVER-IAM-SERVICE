package kh.edu.istad.iam.rest.security;

import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.UUID;

public class RevokedSessionFilter extends OncePerRequestFilter {

    private final SecuritySessionRepository sessions;

    public RevokedSessionFilter(SecuritySessionRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            String sessionId = jwtAuthentication.getToken().getClaimAsString("sid");
            String subject = jwtAuthentication.getToken().getSubject();

            if (sessionId != null && subject != null) {
                try {
                    UUID sessionUuid = UUID.fromString(sessionId);
                    UUID userUuid = UUID.fromString(subject);
                    if (!sessions.isActive(sessionUuid, userUuid)) {
                        response.sendError(
                                HttpServletResponse.SC_UNAUTHORIZED,
                                "The security session has been revoked"
                        );
                        return;
                    }
                    sessions.touch(sessionUuid, java.time.Instant.now());
                } catch (IllegalArgumentException invalidClaim) {
                    response.sendError(
                            HttpServletResponse.SC_UNAUTHORIZED,
                            "The security session claim is invalid"
                    );
                    return;
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}
