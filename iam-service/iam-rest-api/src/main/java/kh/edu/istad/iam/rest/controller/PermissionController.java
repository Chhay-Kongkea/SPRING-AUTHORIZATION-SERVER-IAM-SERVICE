package kh.edu.istad.iam.rest.controller;

import jakarta.validation.Valid;
import kh.edu.istad.iam.domain.command.CreatePermissionCommand;
import kh.edu.istad.iam.domain.command.PageQuery;
import kh.edu.istad.iam.domain.port.out.PermissionRepository;
import kh.edu.istad.iam.domain.result.PermissionResult;
import kh.edu.istad.iam.domain.usecase.CreatePermissionUseCase;
import kh.edu.istad.iam.domain.usecase.GetPermissionUseCase;
import kh.edu.istad.iam.domain.usecase.ListPermissionsUseCase;
import kh.edu.istad.iam.domain.valueobject.PermissionId;
import kh.edu.istad.iam.rest.dto.request.CreatePermissionRequest;
import kh.edu.istad.iam.rest.dto.response.PageResponse;
import kh.edu.istad.iam.rest.dto.response.PermissionResponse;
import kh.edu.istad.iam.rest.support.RequestAuditSupport;
import kh.edu.istad.iam.rest.support.ResponseMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/permissions")
public class PermissionController {

    private final CreatePermissionUseCase createPermission;
    private final GetPermissionUseCase getPermission;
    private final ListPermissionsUseCase listPermissions;
    private final PermissionRepository permissionRepository;
    private final RequestAuditSupport audit;

    public PermissionController(
            CreatePermissionUseCase createPermission,
            GetPermissionUseCase getPermission,
            ListPermissionsUseCase listPermissions,
            PermissionRepository permissionRepository,
            RequestAuditSupport audit
    ) {
        this.createPermission = createPermission;
        this.getPermission = getPermission;
        this.listPermissions = listPermissions;
        this.permissionRepository = permissionRepository;
        this.audit = audit;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('permission:create')")
    public PermissionResponse create(@Valid @RequestBody CreatePermissionRequest request) {
        PermissionResult created = createPermission.execute(new CreatePermissionCommand(
                request.resource(),
                request.action(),
                request.description()
        ));
        audit.record("PERMISSION_CREATED", "PERMISSION", created.id().value().toString(), created.name(),
                "SUCCESS", Map.of("resource", created.resource(), "action", created.action()));
        return ResponseMapper.permission(created);
    }

    @GetMapping("/{uuid}")
    @PreAuthorize("hasAuthority('permission:read')")
    public PermissionResponse get(@PathVariable("uuid") UUID uuid) {
        return ResponseMapper.permission(getPermission.execute(uuid));
    }

    @GetMapping("/{uuid}/assignment-count")
    @PreAuthorize("hasAuthority('permission:read')")
    public Map<String, Long> assignmentCount(@PathVariable("uuid") UUID uuid) {
        getPermission.execute(uuid);
        return Map.of("activeAssignments", permissionRepository.countActiveAssignments(new PermissionId(uuid)));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('permission:read')")
    public PageResponse<PermissionResponse> list(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", defaultValue = "createdAt") String sort,
            @RequestParam(name = "direction", defaultValue = "DESC") PageQuery.SortDirection direction,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "active", required = false) Boolean active
    ) {
        return PageResponse.from(
                listPermissions.execute(new PageQuery(page, size, sort, direction), search, active),
                ResponseMapper::permission
        );
    }
}
