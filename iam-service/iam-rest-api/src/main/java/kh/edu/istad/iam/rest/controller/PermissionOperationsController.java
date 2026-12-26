package kh.edu.istad.iam.rest.controller;

import jakarta.validation.Valid;
import kh.edu.istad.iam.domain.command.UpdatePermissionCommand;
import kh.edu.istad.iam.domain.result.PermissionResult;
import kh.edu.istad.iam.domain.usecase.*;
import kh.edu.istad.iam.rest.dto.request.UpdatePermissionRequest;
import kh.edu.istad.iam.rest.dto.response.PermissionResponse;
import kh.edu.istad.iam.rest.support.RequestAuditSupport;
import kh.edu.istad.iam.rest.support.ResponseMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/permissions/{permissionUuid}")
public class PermissionOperationsController {

    private final UpdatePermissionUseCase update;
    private final ActivatePermissionUseCase activate;
    private final DeactivatePermissionUseCase deactivate;
    private final DeletePermissionUseCase delete;
    private final RequestAuditSupport audit;

    public PermissionOperationsController(
            UpdatePermissionUseCase update,
            ActivatePermissionUseCase activate,
            DeactivatePermissionUseCase deactivate,
            DeletePermissionUseCase delete,
            RequestAuditSupport audit
    ) {
        this.update = update;
        this.activate = activate;
        this.deactivate = deactivate;
        this.delete = delete;
        this.audit = audit;
    }

    @PatchMapping
    @PreAuthorize("hasAuthority('permission:update')")
    public PermissionResponse update(
            @PathVariable("permissionUuid") UUID permissionUuid,
            @Valid @RequestBody UpdatePermissionRequest request
    ) {
        PermissionResult updated = update.execute(new UpdatePermissionCommand(
                permissionUuid,
                request.resource(),
                request.action(),
                request.description()
        ));
        audit.record("PERMISSION_UPDATED", "PERMISSION", permissionUuid.toString(), updated.name(), "SUCCESS", Map.of());
        return ResponseMapper.permission(updated);
    }

    @PostMapping("/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('permission:update')")
    public void activate(@PathVariable("permissionUuid") UUID permissionUuid) {
        activate.execute(permissionUuid);
        audit.record("PERMISSION_ACTIVATED", "PERMISSION", permissionUuid.toString(), null, "SUCCESS", Map.of());
    }

    @PostMapping("/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('permission:update')")
    public void deactivate(@PathVariable("permissionUuid") UUID permissionUuid) {
        deactivate.execute(permissionUuid);
        audit.record("PERMISSION_DEACTIVATED", "PERMISSION", permissionUuid.toString(), null, "SUCCESS", Map.of());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('permission:delete')")
    public void delete(@PathVariable("permissionUuid") UUID permissionUuid) {
        delete.execute(permissionUuid);
        audit.record("PERMISSION_DELETED", "PERMISSION", permissionUuid.toString(), null, "SUCCESS", Map.of());
    }
}
