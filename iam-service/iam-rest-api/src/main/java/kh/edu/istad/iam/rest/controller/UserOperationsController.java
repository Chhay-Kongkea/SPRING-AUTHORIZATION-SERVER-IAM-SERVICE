package kh.edu.istad.iam.rest.controller;

import jakarta.validation.Valid;
import kh.edu.istad.iam.domain.command.*;
import kh.edu.istad.iam.domain.exception.ConflictDomainException;
import kh.edu.istad.iam.domain.port.out.CurrentActorProvider;
import kh.edu.istad.iam.domain.usecase.*;
import kh.edu.istad.iam.domain.valueobject.PermissionEffect;
import kh.edu.istad.iam.rest.dto.request.AssignmentRequests;
import kh.edu.istad.iam.rest.dto.request.ResetPasswordRequest;
import kh.edu.istad.iam.rest.dto.response.IdentityResponse;
import kh.edu.istad.iam.rest.support.RequestAuditSupport;
import kh.edu.istad.iam.rest.support.ResponseMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/users/{userUuid}")
public class UserOperationsController {

    private final EnableUserUseCase enable;
    private final DisableUserUseCase disable;
    private final LockUserUseCase lock;
    private final UnlockUserUseCase unlock;
    private final ResetUserPasswordUseCase resetPassword;
    private final AssignRolesToUserUseCase assignRoles;
    private final RevokeRoleFromUserUseCase revokeRole;
    private final GrantPermissionsToUserUseCase grantPermissions;
    private final RevokePermissionFromUserUseCase revokePermission;
    private final GetUserIdentitiesUseCase identities;
    private final UnlinkIdentityUseCase unlinkIdentity;
    private final RevokeSecuritySessionUseCase revokeSessions;
    private final CurrentActorProvider actorProvider;
    private final RequestAuditSupport audit;

    public UserOperationsController(
            EnableUserUseCase enable,
            DisableUserUseCase disable,
            LockUserUseCase lock,
            UnlockUserUseCase unlock,
            ResetUserPasswordUseCase resetPassword,
            AssignRolesToUserUseCase assignRoles,
            RevokeRoleFromUserUseCase revokeRole,
            GrantPermissionsToUserUseCase grantPermissions,
            RevokePermissionFromUserUseCase revokePermission,
            GetUserIdentitiesUseCase identities,
            UnlinkIdentityUseCase unlinkIdentity,
            RevokeSecuritySessionUseCase revokeSessions,
            CurrentActorProvider actorProvider,
            RequestAuditSupport audit
    ) {
        this.enable = enable;
        this.disable = disable;
        this.lock = lock;
        this.unlock = unlock;
        this.resetPassword = resetPassword;
        this.assignRoles = assignRoles;
        this.revokeRole = revokeRole;
        this.grantPermissions = grantPermissions;
        this.revokePermission = revokePermission;
        this.identities = identities;
        this.unlinkIdentity = unlinkIdentity;
        this.revokeSessions = revokeSessions;
        this.actorProvider = actorProvider;
        this.audit = audit;
    }

    @PostMapping("/enable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('user:update')")
    public void enable(@PathVariable("userUuid") UUID userUuid) {
        enable.execute(userUuid);
        audit.record("USER_ENABLED", "USER", userUuid.toString(), null, "SUCCESS", Map.of());
    }

    @PostMapping("/disable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('user:update')")
    public void disable(@PathVariable("userUuid") UUID userUuid) {
        if (userUuid.toString().equals(actorProvider.getCurrentActor())) {
            throw new ConflictDomainException("You cannot disable your own account");
        }
        disable.execute(userUuid);
        revokeSessions.adminRevokeAll(userUuid);
        audit.record("USER_DISABLED", "USER", userUuid.toString(), null, "SUCCESS", Map.of("sessionsRevoked", true));
    }

    @PostMapping("/lock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('user:update')")
    public void lock(@PathVariable("userUuid") UUID userUuid) {
        if (userUuid.toString().equals(actorProvider.getCurrentActor())) {
            throw new ConflictDomainException("You cannot lock your own account");
        }
        lock.execute(userUuid);
        revokeSessions.adminRevokeAll(userUuid);
        audit.record("USER_LOCKED", "USER", userUuid.toString(), null, "SUCCESS", Map.of("sessionsRevoked", true));
    }

    @PostMapping("/unlock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('user:update')")
    public void unlock(@PathVariable("userUuid") UUID userUuid) {
        unlock.execute(userUuid);
        audit.record("USER_UNLOCKED", "USER", userUuid.toString(), null, "SUCCESS", Map.of());
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('user:update')")
    public void resetPassword(
            @PathVariable("userUuid") UUID userUuid,
            @Valid @RequestBody ResetPasswordRequest request
    ) {
        resetPassword.execute(new ResetUserPasswordCommand(userUuid, request.newPassword()));
        int revoked = revokeSessions.adminRevokeAll(userUuid);
        audit.record("USER_PASSWORD_RESET", "USER", userUuid.toString(), null,
                "SUCCESS", Map.of("sessionsRevoked", revoked));
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('user:assign')")
    public Object assignRoles(
            @PathVariable("userUuid") UUID userUuid,
            @Valid @RequestBody AssignmentRequests.RoleAssignments request
    ) {
        Object result = assignRoles.execute(new AssignRolesToUserCommand(
                userUuid,
                request.roleUuids(),
                request.expiresAt(),
                request.reason()
        ));
        audit.record("USER_ROLES_ASSIGNED", "USER", userUuid.toString(), null,
                "SUCCESS", Map.of("roleCount", request.roleUuids().size(),
                        "reason", request.reason() == null ? "" : request.reason()));
        return result;
    }

    @DeleteMapping("/roles/{roleUuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('user:assign')")
    public void revokeRole(
            @PathVariable("userUuid") UUID userUuid,
            @PathVariable("roleUuid") UUID roleUuid,
            @RequestParam(name = "reason", defaultValue = "Revoked by administrator") String reason
    ) {
        revokeRole.execute(new RevokeRoleFromUserCommand(userUuid, roleUuid, reason));
        audit.record("USER_ROLE_REVOKED", "USER", userUuid.toString(), null,
                "SUCCESS", Map.of("roleUuid", roleUuid.toString(), "reason", reason));
    }

    @PostMapping("/permissions")
    @PreAuthorize("hasAuthority('user:assign')")
    public Object grantPermissions(
            @PathVariable("userUuid") UUID userUuid,
            @Valid @RequestBody AssignmentRequests.PermissionGrants request
    ) {
        PermissionEffect effect = request.effect() == null ? PermissionEffect.GRANT : request.effect();
        Object result = grantPermissions.execute(new GrantPermissionsToUserCommand(
                userUuid,
                request.permissionUuids(),
                effect,
                request.expiresAt(),
                request.reason()
        ));
        audit.record("USER_PERMISSIONS_ASSIGNED", "USER", userUuid.toString(), null,
                "SUCCESS", Map.of("permissionCount", request.permissionUuids().size(),
                        "effect", effect.name(),
                        "reason", request.reason() == null ? "" : request.reason()));
        return result;
    }

    @DeleteMapping("/permissions/{permissionUuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('user:assign')")
    public void revokePermission(
            @PathVariable("userUuid") UUID userUuid,
            @PathVariable("permissionUuid") UUID permissionUuid,
            @RequestParam(name = "effect", defaultValue = "GRANT") PermissionEffect effect,
            @RequestParam(name = "reason", defaultValue = "Revoked by administrator") String reason
    ) {
        revokePermission.execute(new RevokePermissionFromUserCommand(userUuid, permissionUuid, effect, reason));
        audit.record("USER_PERMISSION_REVOKED", "USER", userUuid.toString(), null,
                "SUCCESS", Map.of("permissionUuid", permissionUuid.toString(), "effect", effect.name(), "reason", reason));
    }

    @GetMapping("/identities")
    @PreAuthorize("hasAuthority('user:read')")
    public List<IdentityResponse> identities(@PathVariable("userUuid") UUID userUuid) {
        return identities.execute(userUuid).stream().map(ResponseMapper::identity).toList();
    }

    @DeleteMapping("/identities/{identityUuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('user:update')")
    public void unlink(
            @PathVariable("userUuid") UUID userUuid,
            @PathVariable("identityUuid") UUID identityUuid
    ) {
        unlinkIdentity.execute(new UnlinkIdentityCommand(userUuid, identityUuid));
        audit.record("USER_IDENTITY_UNLINKED", "USER", userUuid.toString(), null,
                "SUCCESS", Map.of("identityUuid", identityUuid.toString()));
    }
}
