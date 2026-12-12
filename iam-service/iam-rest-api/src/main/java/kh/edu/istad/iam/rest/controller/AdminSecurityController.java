package kh.edu.istad.iam.rest.controller;

import kh.edu.istad.iam.domain.port.out.LoginAttemptRepository;
import kh.edu.istad.iam.domain.result.LoginAttemptResult;
import kh.edu.istad.iam.domain.result.SecuritySessionResult;
import kh.edu.istad.iam.domain.usecase.ListSecuritySessionsUseCase;
import kh.edu.istad.iam.domain.usecase.RevokeSecuritySessionUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users/{userUuid}")
@PreAuthorize("hasAuthority('user:read')")
public class AdminSecurityController {
    private final ListSecuritySessionsUseCase sessions;
    private final RevokeSecuritySessionUseCase revoke;
    private final LoginAttemptRepository loginAttempts;

    public AdminSecurityController(ListSecuritySessionsUseCase sessions,
                                    RevokeSecuritySessionUseCase revoke,
                                    LoginAttemptRepository loginAttempts) {
        this.sessions = sessions;
        this.revoke = revoke;
        this.loginAttempts = loginAttempts;
    }

    @GetMapping("/sessions")
    public List<SecuritySessionResult> sessions(@PathVariable UUID userUuid) {
        return sessions.execute(userUuid, null);
    }

    @DeleteMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('user:update')")
    public void revokeSession(@PathVariable UUID userUuid, @PathVariable UUID sessionId) {
        revoke.execute(userUuid, sessionId);
    }

    @DeleteMapping("/sessions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('user:update')")
    public void revokeAll(@PathVariable UUID userUuid) {
        revoke.revokeAllExcept(userUuid, null);
    }

    @GetMapping("/login-history")
    public List<LoginAttemptResult> loginHistory(@PathVariable UUID userUuid,
                                                  @RequestParam(defaultValue = "50") int limit) {
        return loginAttempts.findByUserId(userUuid, Math.max(1, Math.min(limit, 200)));
    }
}
