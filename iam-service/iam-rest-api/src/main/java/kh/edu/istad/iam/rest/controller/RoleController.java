package kh.edu.istad.iam.rest.controller;

import jakarta.validation.Valid;
import kh.edu.istad.iam.domain.command.CreateRoleCommand;
import kh.edu.istad.iam.domain.command.PageQuery;
import kh.edu.istad.iam.domain.port.out.RoleRepository;
import kh.edu.istad.iam.domain.result.RoleResult;
import kh.edu.istad.iam.domain.usecase.CreateRoleUseCase;
import kh.edu.istad.iam.domain.usecase.GetRoleUseCase;
import kh.edu.istad.iam.domain.usecase.ListRolesUseCase;
import kh.edu.istad.iam.domain.valueobject.RoleId;
import kh.edu.istad.iam.rest.dto.request.CreateRoleRequest;
import kh.edu.istad.iam.rest.dto.response.PageResponse;
import kh.edu.istad.iam.rest.dto.response.RoleResponse;
import kh.edu.istad.iam.rest.dto.response.RoleSummaryResponse;
import kh.edu.istad.iam.rest.support.RequestAuditSupport;
import kh.edu.istad.iam.rest.support.ResponseMapper;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final CreateRoleUseCase createRole;
    private final GetRoleUseCase getRole;
    private final ListRolesUseCase listRoles;
    private final RoleRepository roleRepository;
    private final RequestAuditSupport audit;

    public RoleController(
            CreateRoleUseCase createRole,
            GetRoleUseCase getRole,
            ListRolesUseCase listRoles,
            RoleRepository roleRepository,
            RequestAuditSupport audit
    ) {
        this.createRole = createRole;
        this.getRole = getRole;
        this.listRoles = listRoles;
        this.roleRepository = roleRepository;
        this.audit = audit;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('role:create')")
    public RoleResponse create(@Valid @RequestBody CreateRoleRequest request) {
        RoleResult role = createRole.execute(new CreateRoleCommand(
                request.permissionUuids(),
                request.name(),
                request.description()
        ));
        audit.record("ROLE_CREATED", "ROLE", role.id().value().toString(), role.name(),
                "SUCCESS", Map.of("permissionCount", role.permissions().size()));
        return ResponseMapper.role(role);
    }

    @GetMapping("/{uuid}")
    @PreAuthorize("hasAuthority('role:read')")
    public RoleResponse get(@PathVariable("uuid") UUID uuid) {
        return ResponseMapper.role(getRole.execute(uuid));
    }

    @GetMapping("/{uuid}/user-count")
    @PreAuthorize("hasAuthority('role:read')")
    public Map<String, Long> userCount(@PathVariable("uuid") UUID uuid) {
        getRole.execute(uuid);
        return Map.of("activeUsers", roleRepository.countActiveUsers(new RoleId(uuid)));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('role:read')")
    public PageResponse<RoleSummaryResponse> list(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", defaultValue = "createdAt") String sort,
            @RequestParam(name = "direction", defaultValue = "DESC") PageQuery.SortDirection direction,
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "active", required = false) Boolean active
    ) {
        return PageResponse.from(listRoles.execute(new PageQuery(page, size, sort, direction), search, active),
                ResponseMapper::roleSummary);
    }
}
