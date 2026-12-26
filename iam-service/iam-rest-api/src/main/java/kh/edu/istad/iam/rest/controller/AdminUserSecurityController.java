package kh.edu.istad.iam.rest.controller;

import kh.edu.istad.iam.domain.command.PageQuery;
import kh.edu.istad.iam.domain.entity.User;
import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.port.out.AccountDeactivationRepository;
import kh.edu.istad.iam.domain.port.out.LoginHistoryRepository;
import kh.edu.istad.iam.domain.port.out.SecuritySessionRepository;
import kh.edu.istad.iam.domain.port.out.UserRepository;
import kh.edu.istad.iam.domain.result.SecuritySessionResult;
import kh.edu.istad.iam.domain.usecase.GetUserIdentitiesUseCase;
import kh.edu.istad.iam.domain.usecase.RevokeSecuritySessionUseCase;
import kh.edu.istad.iam.domain.valueobject.UserId;
import kh.edu.istad.iam.rest.dto.response.AdminSecuritySessionResponse;
import kh.edu.istad.iam.rest.dto.response.AdminUserSecurityResponse;
import kh.edu.istad.iam.rest.dto.response.LoginAttemptResponse;
import kh.edu.istad.iam.rest.dto.response.PageResponse;
import kh.edu.istad.iam.rest.support.RequestAuditSupport;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/users/{userUuid}")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserSecurityController {

    private final UserRepository users;
    private final SecuritySessionRepository sessions;
    private final RevokeSecuritySessionUseCase revokeSessions;
    private final LoginHistoryRepository loginHistory;
    private final GetUserIdentitiesUseCase identities;
    private final AccountDeactivationRepository deactivations;
    private final RequestAuditSupport audit;

    public AdminUserSecurityController(
            UserRepository users,
            SecuritySessionRepository sessions,
            RevokeSecuritySessionUseCase revokeSessions,
            LoginHistoryRepository loginHistory,
            GetUserIdentitiesUseCase identities,
            AccountDeactivationRepository deactivations,
            RequestAuditSupport audit
    ) {
        this.users = users;
        this.sessions = sessions;
        this.revokeSessions = revokeSessions;
        this.loginHistory = loginHistory;
        this.identities = identities;
        this.deactivations = deactivations;
        this.audit = audit;
    }

    @GetMapping("/sessions")
    public List<AdminSecuritySessionResponse> sessions(
            @PathVariable("userUuid") UUID userUuid,
            @RequestParam(name = "status", defaultValue = "ALL") String status
    ) {
        requireUser(userUuid);
        Instant now = Instant.now();
        String filter = status == null ? "ALL" : status.trim().toUpperCase(Locale.ROOT);
        return sessions.findAllByUserId(userUuid, now).stream()
                .map(s -> toSessionResponse(s, now))
                .filter(s -> "ALL".equals(filter) || s.status().equalsIgnoreCase(filter))
                .toList();
    }

    @DeleteMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeSession(
            @PathVariable("userUuid") UUID userUuid,
            @PathVariable("sessionId") UUID sessionId
    ) {
        requireUser(userUuid);
        revokeSessions.adminRevoke(userUuid, sessionId);
        audit.record("SESSION_REVOKED", "USER", userUuid.toString(), null,
                "SUCCESS", Map.of("sessionId", sessionId.toString()));
    }

    @DeleteMapping("/sessions")
    public Map<String, Integer> revokeAllSessions(@PathVariable("userUuid") UUID userUuid) {
        requireUser(userUuid);
        int revoked = revokeSessions.adminRevokeAll(userUuid);
        audit.record("ALL_SESSIONS_REVOKED", "USER", userUuid.toString(), null,
                "SUCCESS", Map.of("revokedCount", revoked));
        return Map.of("revokedCount", revoked);
    }

    @GetMapping("/login-history")
    public PageResponse<LoginAttemptResponse> loginHistory(
            @PathVariable("userUuid") UUID userUuid,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "direction", defaultValue = "DESC") PageQuery.SortDirection direction,
            @RequestParam(name = "successful", required = false) Boolean successful,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        requireUser(userUuid);
        var result = loginHistory.search(
                userUuid,
                successful,
                search,
                from,
                to,
                new PageQuery(page, Math.min(Math.max(size, 1), 100), "occurredAt", direction)
        );
        return PageResponse.from(result, a -> new LoginAttemptResponse(
                a.successful(), a.occurredAt(), a.ipAddress(), a.userAgent(), a.failureReason()
        ));
    }

    @GetMapping("/security")
    public AdminUserSecurityResponse securityStatus(@PathVariable("userUuid") UUID userUuid) {
        User user = requireUser(userUuid);
        Instant now = Instant.now();
        int activeSessions = sessions.findActiveByUserId(userUuid, now, null).size();
        var userIdentities = identities.execute(userUuid);
        List<String> providers = userIdentities.stream()
                .map(i -> i.provider().toString())
                .distinct()
                .sorted()
                .toList();
        var deactivation = deactivations.findByUserId(userUuid)
                .map(d -> new AdminUserSecurityResponse.DeactivationSummary(d.status(), d.reason(), d.requestedAt()))
                .orElse(null);

        return new AdminUserSecurityResponse(
                user.getId().value(),
                user.getUsername(),
                user.getEmail(),
                user.isEmailVerified(),
                user.isEnabled(),
                !user.isAccountNonLocked(),
                !user.isAccountNonExpired(),
                !user.isCredentialsNonExpired(),
                user.getFailedLoginAttempts(),
                user.getLastLoginAt(),
                user.getPasswordChangedAt(),
                activeSessions,
                userIdentities.size(),
                providers,
                deactivation
        );
    }

    private User requireUser(UUID userUuid) {
        return users.findById(new UserId(userUuid))
                .orElseThrow(() -> new NotFoundDomainException("User not found: " + userUuid));
    }

    private AdminSecuritySessionResponse toSessionResponse(SecuritySessionResult s, Instant now) {
        String status;
        if (s.revoked()) {
            status = "REVOKED";
        } else if (s.expiresAt().isBefore(now)) {
            status = "EXPIRED";
        } else {
            status = "ACTIVE";
        }
        return new AdminSecuritySessionResponse(
                s.sessionId(),
                status,
                s.createdAt(),
                s.lastActivityAt(),
                s.expiresAt(),
                s.ipAddress(),
                s.userAgent()
        );
    }
}
