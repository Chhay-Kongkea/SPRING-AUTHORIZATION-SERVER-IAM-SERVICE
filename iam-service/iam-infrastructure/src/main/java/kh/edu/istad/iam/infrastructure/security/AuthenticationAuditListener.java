package kh.edu.istad.iam.infrastructure.security;

import kh.edu.istad.iam.domain.command.RecordLoginAttemptCommand;
import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.usecase.RecordLoginAttemptUseCase;
import kh.edu.istad.iam.domain.usecase.RecordLoginHistoryUseCase;
import kh.edu.istad.iam.domain.port.out.UserRepository;
import kh.edu.istad.iam.domain.valueobject.UserId;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

@Component
public class AuthenticationAuditListener {
    private final RecordLoginAttemptUseCase recordLoginAttempt;
    private final RecordLoginHistoryUseCase recordLoginHistory;
    private final UserRepository users;

    public AuthenticationAuditListener(RecordLoginAttemptUseCase recordLoginAttempt,
                                       RecordLoginHistoryUseCase recordLoginHistory,
                                       UserRepository users) {
        this.recordLoginAttempt = recordLoginAttempt;
        this.recordLoginHistory = recordLoginHistory;
        this.users = users;
    }

    @EventListener
    public void onAuthenticationSuccess(AuthenticationSuccessEvent event) {
        Object principal = event.getAuthentication().getPrincipal();
        if (principal instanceof IamPrincipal iamPrincipal) {
            recordLoginAttempt.execute(new RecordLoginAttemptCommand(iamPrincipal.getUsername(), true));
            recordLoginHistory.execute(iamPrincipal.userId(), true, ipAddress(), userAgent(), null);
        }
    }

    @EventListener
    public void onAuthenticationFailure(AbstractAuthenticationFailureEvent event) {
        Object principal = event.getAuthentication().getPrincipal();
        if (principal instanceof String username && !username.isBlank()) {
            try {
                recordLoginAttempt.execute(new RecordLoginAttemptCommand(username, false));
                users.findByUsername(username).map(user -> user.getId().value())
                        .ifPresent(id -> recordLoginHistory.execute(id, false, ipAddress(), userAgent(), event.getException().getMessage()));
            } catch (NotFoundDomainException ignored) {
            }
        }
    }

    private String ipAddress() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servlet) return servlet.getRequest().getRemoteAddr();
        return null;
    }

    private String userAgent() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servlet) return servlet.getRequest().getHeader("User-Agent");
        return null;
    }
}
