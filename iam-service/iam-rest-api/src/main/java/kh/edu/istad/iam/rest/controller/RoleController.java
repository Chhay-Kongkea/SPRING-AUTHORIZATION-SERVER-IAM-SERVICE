package kh.edu.istad.iam.rest.controller;

import kh.edu.istad.iam.domain.command.CreateRoleCommand;
import kh.edu.istad.iam.domain.command.PageQuery;
import kh.edu.istad.iam.domain.result.PageResult;
import kh.edu.istad.iam.domain.result.RoleResult;
import kh.edu.istad.iam.domain.result.RoleSummaryResult;
import kh.edu.istad.iam.domain.usecase.CreateRoleUseCase;
import kh.edu.istad.iam.domain.usecase.AssignPermissionsToRoleUseCase;
import kh.edu.istad.iam.domain.usecase.GetRoleUseCase;
import kh.edu.istad.iam.domain.usecase.ListRolesUseCase;
import kh.edu.istad.iam.rest.dto.request.CreateRoleRequest;
import kh.edu.istad.iam.rest.dto.response.PageResponse;
import kh.edu.istad.iam.rest.dto.response.RoleSummaryResponse;
import kh.edu.istad.iam.rest.support.ResponseMapper;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final CreateRoleUseCase createRole;
    private final GetRoleUseCase getRole;
    private final ListRolesUseCase listRoles;

    public RoleController(
            CreateRoleUseCase createRole,
            GetRoleUseCase getRole,
            ListRolesUseCase listRoles
    ) {
        this.createRole = createRole;
        this.getRole = getRole;
        this.listRoles = listRoles;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('role:create')")
    public RoleResult create(@Valid @RequestBody CreateRoleRequest request) {
        RoleResult role = createRole.execute(new CreateRoleCommand(
                request.permissionUuids(),
                request.name(),
                request.description()
        ));

        return role;
    }

    @GetMapping("/{uuid}")
    @PreAuthorize("hasAuthority('role:read')")
    public RoleResult get(@PathVariable("uuid") UUID uuid) {
        return getRole.execute(uuid);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('role:read')")
    public PageResponse<RoleSummaryResponse> list(
            @RequestParam(name = "page",defaultValue = "0") int page,
            @RequestParam(name = "size",defaultValue = "20") int size,
            @RequestParam(name = "sort",defaultValue = "createdAt") String sort,
            @RequestParam(name = "direction",defaultValue = "DESC") PageQuery.SortDirection direction
    ) {
        return PageResponse.from(listRoles.execute(new PageQuery(page, size, sort, direction)),
                ResponseMapper::roleSummary);
    }
}
