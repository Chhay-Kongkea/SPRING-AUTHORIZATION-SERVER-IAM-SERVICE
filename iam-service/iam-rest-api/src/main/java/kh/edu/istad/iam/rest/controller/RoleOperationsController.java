package kh.edu.istad.iam.rest.controller;

import jakarta.validation.Valid;
import kh.edu.istad.iam.domain.command.AssignPermissionsToRoleCommand;
import kh.edu.istad.iam.domain.command.RevokePermissionFromRoleCommand;
import kh.edu.istad.iam.domain.command.UpdateRoleCommand;
import kh.edu.istad.iam.domain.entity.Permission;
import kh.edu.istad.iam.domain.entity.Role;
import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.port.out.PermissionRepository;
import kh.edu.istad.iam.domain.port.out.RoleRepository;
import kh.edu.istad.iam.domain.result.RoleResult;
import kh.edu.istad.iam.domain.usecase.*;
import kh.edu.istad.iam.domain.valueobject.RoleId;
import kh.edu.istad.iam.rest.dto.request.AssignmentRequests;
import kh.edu.istad.iam.rest.dto.request.UpdateRoleRequest;
import kh.edu.istad.iam.rest.dto.response.RolePermissionDetailResponse;
import kh.edu.istad.iam.rest.dto.response.RoleResponse;
import kh.edu.istad.iam.rest.support.RequestAuditSupport;
import kh.edu.istad.iam.rest.support.ResponseMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/roles/{roleUuid}")
public class RoleOperationsController {

    private final UpdateRoleUseCase update;
    private final ActivateRoleUseCase activate;
    private final DeactivateRoleUseCase deactivate;
    private final DeleteRoleUseCase delete;
    private final AssignPermissionsToRoleUseCase assignPermissions;
    private final RevokePermissionFromRoleUseCase revokePermission;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RequestAuditSupport audit;

    public RoleOperationsController(
            UpdateRoleUseCase update,
            ActivateRoleUseCase activate,
            DeactivateRoleUseCase deactivate,
            DeleteRoleUseCase delete,
            AssignPermissionsToRoleUseCase assignPermissions,
            RevokePermissionFromRoleUseCase revokePermission,
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            RequestAuditSupport audit
    ) {
        this.update = update;
        this.activate = activate;
        this.deactivate = deactivate;
        this.delete = delete;
        this.assignPermissions = assignPermissions;
        this.revokePermission = revokePermission;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.audit = audit;
    }

    @PatchMapping
    @PreAuthorize("hasAuthority('role:update')")
    public RoleResponse update(
            @PathVariable("roleUuid") UUID roleUuid,
            @Valid @RequestBody UpdateRoleRequest request
    ) {
        RoleResult updated = update.execute(new UpdateRoleCommand(
                roleUuid,
                request.name(),
                request.description()
        ));
        audit.record("ROLE_UPDATED", "ROLE", roleUuid.toString(), updated.name(), "SUCCESS", Map.of());
        return ResponseMapper.role(updated);
    }

    @PostMapping("/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('role:update')")
    public void activate(@PathVariable("roleUuid") UUID roleUuid) {
        activate.execute(roleUuid);
        audit.record("ROLE_ACTIVATED", "ROLE", roleUuid.toString(), null, "SUCCESS", Map.of());
    }

    @PostMapping("/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('role:update')")
    public void deactivate(@PathVariable("roleUuid") UUID roleUuid) {
        deactivate.execute(roleUuid);
        audit.record("ROLE_DEACTIVATED", "ROLE", roleUuid.toString(), null, "SUCCESS", Map.of());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('role:delete')")
    public void delete(@PathVariable("roleUuid") UUID roleUuid) {
        delete.execute(roleUuid);
        audit.record("ROLE_DELETED", "ROLE", roleUuid.toString(), null, "SUCCESS", Map.of());
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('role:read')")
    public List<RolePermissionDetailResponse> listPermissions(@PathVariable("roleUuid") UUID roleUuid) {
        Role role = roleRepository.findById(new RoleId(roleUuid))
                .orElseThrow(() -> new NotFoundDomainException("Role not found: " + roleUuid));
        Instant now = Instant.now();
        return role.getPermissions().stream()
                .filter(rp -> rp.isActive() && (rp.getExpiresAt() == null || rp.getExpiresAt().isAfter(now)))
                .map(rp -> {
                    Permission p = permissionRepository.findById(rp.getPermissionId()).orElse(null);
                    if (p == null) return null;
                    return new RolePermissionDetailResponse(
                            p.getId().value(),
                            p.getName(),
                            p.getResource(),
                            p.getAction(),
                            p.getDescription(),
                            p.isActive(),
                            rp.getAssignedAt(),
                            rp.getExpiresAt(),
                            rp.getReason()
                    );
                })
                .filter(java.util.Objects::nonNull)
                .sorted(Comparator.comparing(RolePermissionDetailResponse::name))
                .toList();
    }

    @PostMapping("/permissions")
    @PreAuthorize("hasAuthority('role:assign')")
    public Object assignPermissions(
            @PathVariable("roleUuid") UUID roleUuid,
            @Valid @RequestBody AssignmentRequests.RolePermissions request
    ) {
        Object result = assignPermissions.execute(new AssignPermissionsToRoleCommand(
                roleUuid,
                request.permissionUuids(),
                request.expiresAt(),
                request.reason()
        ));
        audit.record("ROLE_PERMISSIONS_ASSIGNED", "ROLE", roleUuid.toString(), null,
                "SUCCESS", Map.of("permissionCount", request.permissionUuids().size()));
        return result;
    }

    @DeleteMapping("/permissions/{permissionUuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('role:assign')")
    public void revokePermission(
            @PathVariable("roleUuid") UUID roleUuid,
            @PathVariable("permissionUuid") UUID permissionUuid,
            @RequestParam(name = "reason", defaultValue = "Revoked by administrator") String reason
    ) {
        revokePermission.execute(new RevokePermissionFromRoleCommand(
                roleUuid,
                permissionUuid,
                reason
        ));
        audit.record("ROLE_PERMISSION_REVOKED", "ROLE", roleUuid.toString(), null,
                "SUCCESS", Map.of("permissionUuid", permissionUuid.toString(), "reason", reason));
    }
}
