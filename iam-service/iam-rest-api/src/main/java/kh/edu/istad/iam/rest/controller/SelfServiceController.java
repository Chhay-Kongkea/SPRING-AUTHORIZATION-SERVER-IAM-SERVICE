package kh.edu.istad.iam.rest.controller;

import jakarta.validation.Valid;
import kh.edu.istad.iam.domain.command.ChangePasswordCommand;
import kh.edu.istad.iam.domain.command.UnlinkIdentityCommand;
import kh.edu.istad.iam.domain.usecase.ChangePasswordUseCase;
import kh.edu.istad.iam.domain.usecase.ListLoginHistoryUseCase;
import kh.edu.istad.iam.domain.usecase.ListAccountActivityUseCase;
import kh.edu.istad.iam.domain.usecase.GetAccountDeactivationUseCase;
import kh.edu.istad.iam.domain.usecase.RequestAccountDeactivationUseCase;
import kh.edu.istad.iam.domain.usecase.ListSecuritySessionsUseCase;
import kh.edu.istad.iam.domain.usecase.RevokeSecuritySessionUseCase;
import kh.edu.istad.iam.domain.port.out.AccountActivityRepository;
import kh.edu.istad.iam.domain.usecase.GetUserIdentitiesUseCase;
import kh.edu.istad.iam.domain.usecase.GetUserUseCase;
import kh.edu.istad.iam.domain.usecase.UnlinkIdentityUseCase;
import kh.edu.istad.iam.domain.usecase.UpdateUserProfileUseCase;
import kh.edu.istad.iam.rest.dto.request.ChangePasswordRequest;
import kh.edu.istad.iam.rest.dto.request.DeactivationRequest;
import kh.edu.istad.iam.rest.dto.request.UpdateUserProfileRequest;
import kh.edu.istad.iam.rest.dto.response.IdentityResponse;
import kh.edu.istad.iam.rest.dto.response.UserResponse;
import kh.edu.istad.iam.rest.dto.response.LoginAttemptResponse;
import kh.edu.istad.iam.rest.dto.response.AccountActivityResponse;
import kh.edu.istad.iam.rest.dto.response.AccountDeactivationResponse;
import kh.edu.istad.iam.rest.dto.response.SecuritySessionResponse;
import kh.edu.istad.iam.rest.support.CurrentUser;
import kh.edu.istad.iam.rest.support.ResponseMapper;
import kh.edu.istad.iam.rest.support.UserResponseAssembler;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@PreAuthorize("isAuthenticated()")
@RequestMapping("/api/me")
public class SelfServiceController {

    private final GetUserUseCase getUser;
    private final UpdateUserProfileUseCase updateProfile;
    private final ChangePasswordUseCase changePassword;
    private final GetUserIdentitiesUseCase identities;
    private final UnlinkIdentityUseCase unlinkIdentity;
    private final UserResponseAssembler assembler;
    private final ListLoginHistoryUseCase loginHistory;
    private final ListAccountActivityUseCase accountActivity;
    private final GetAccountDeactivationUseCase getDeactivation;
    private final RequestAccountDeactivationUseCase requestDeactivation;
    private final AccountActivityRepository activityRepository;
    private final ListSecuritySessionsUseCase listSessions;
    private final RevokeSecuritySessionUseCase revokeSessions;

    public SelfServiceController(GetUserUseCase getUser, UpdateUserProfileUseCase updateProfile,
                                 ChangePasswordUseCase changePassword, GetUserIdentitiesUseCase identities,
                                 UnlinkIdentityUseCase unlinkIdentity, UserResponseAssembler assembler,
                                 ListLoginHistoryUseCase loginHistory, ListAccountActivityUseCase accountActivity,
                                 GetAccountDeactivationUseCase getDeactivation, RequestAccountDeactivationUseCase requestDeactivation,
                                 AccountActivityRepository activityRepository, ListSecuritySessionsUseCase listSessions,
                                 RevokeSecuritySessionUseCase revokeSessions) {
        this.getUser = getUser;
        this.updateProfile = updateProfile;
        this.changePassword = changePassword;
        this.identities = identities;
        this.unlinkIdentity = unlinkIdentity;
        this.assembler = assembler;
        this.loginHistory = loginHistory;
        this.accountActivity = accountActivity;
        this.getDeactivation = getDeactivation;
        this.requestDeactivation = requestDeactivation;
        this.activityRepository = activityRepository;
        this.listSessions = listSessions;
        this.revokeSessions = revokeSessions;
    }

    @GetMapping
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return assembler.assemble(getUser.execute(CurrentUser.id(jwt)));
    }

    @PatchMapping
    public UserResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateUserProfileRequest request) {
        var userId = CurrentUser.id(jwt);
        var result = updateProfile.execute(UserController.toCommand(userId, request));
        activityRepository.save(userId, "PROFILE_UPDATED", "Profile information updated");
        return assembler.assemble(result);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChangePasswordRequest request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new IllegalArgumentException("Password confirmation does not match");
        }
        var userId = CurrentUser.id(jwt);
        changePassword.execute(new ChangePasswordCommand(userId, request.currentPassword(), request.newPassword()));
        activityRepository.save(userId, "PASSWORD_CHANGED", "Password changed");
    }

    @GetMapping("/identities")
    public List<IdentityResponse> identities(@AuthenticationPrincipal Jwt jwt) {
        return identities.execute(CurrentUser.id(jwt)).stream().map(ResponseMapper::identity).toList();
    }

    @DeleteMapping("/identities/{identityUuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(@AuthenticationPrincipal Jwt jwt,
                       @PathVariable("identityUuid") UUID identityUuid) {
        unlinkIdentity.execute(new UnlinkIdentityCommand(CurrentUser.id(jwt), identityUuid));
    }

    @GetMapping("/login-history")
    public List<LoginAttemptResponse> loginHistory(@AuthenticationPrincipal Jwt jwt,
                                                   @RequestParam(defaultValue = "50") int limit) {
        return loginHistory.execute(CurrentUser.id(jwt), limit).stream()
                .map(a -> new LoginAttemptResponse(a.successful(), a.occurredAt(), a.ipAddress(), a.userAgent(), a.failureReason())).toList();
    }

    @GetMapping("/activity")
    public List<AccountActivityResponse> activity(@AuthenticationPrincipal Jwt jwt,
                                                  @RequestParam(defaultValue = "50") int limit,
                                                  @RequestParam(required = false) String eventType) {
        return accountActivity.execute(CurrentUser.id(jwt), limit, eventType).stream()
                .map(a -> new AccountActivityResponse(a.id(), a.eventType(), a.description(), a.occurredAt())).toList();
    }

    @GetMapping("/deactivation")
    public AccountDeactivationResponse deactivation(@AuthenticationPrincipal Jwt jwt) {
        return getDeactivation.execute(CurrentUser.id(jwt)).map(d -> new AccountDeactivationResponse(d.id(), d.status(), d.reason(), d.requestedAt())).orElse(null);
    }

    @PostMapping("/deactivation")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountDeactivationResponse requestDeactivation(@AuthenticationPrincipal Jwt jwt,
                                                           @Valid @RequestBody DeactivationRequest request) {
        var result = requestDeactivation.execute(CurrentUser.id(jwt), request.reason());
        return new AccountDeactivationResponse(result.id(), result.status(), result.reason(), result.requestedAt());
    }

    @GetMapping("/sessions")
    public List<SecuritySessionResponse> sessions(@AuthenticationPrincipal Jwt jwt) {
        UUID current = currentSessionId(jwt);
        return listSessions.execute(CurrentUser.id(jwt), current).stream()
                .map(s -> new SecuritySessionResponse(s.sessionId(), s.createdAt(), s.lastActivityAt(),
                        s.expiresAt(), s.ipAddress(), s.userAgent(), s.current()))
                .toList();
    }

    @DeleteMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeSession(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID sessionId) {
        revokeSessions.execute(CurrentUser.id(jwt), sessionId);
    }

    @PostMapping("/sessions/revoke-others")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeOtherSessions(@AuthenticationPrincipal Jwt jwt) {
        revokeSessions.revokeOthers(CurrentUser.id(jwt), currentSessionId(jwt));
    }

    @PostMapping("/sessions/current/revoke")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeCurrentSession(@AuthenticationPrincipal Jwt jwt) {
        revokeSessions.execute(CurrentUser.id(jwt), currentSessionId(jwt));
    }

    private UUID currentSessionId(Jwt jwt) {
        try {
            return UUID.fromString(jwt.getClaimAsString("sid"));
        } catch (RuntimeException exception) {
            throw new IllegalStateException("The access token is not bound to a security session");
        }
    }
}
