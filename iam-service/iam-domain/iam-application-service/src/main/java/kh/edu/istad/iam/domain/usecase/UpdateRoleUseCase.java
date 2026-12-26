package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.command.UpdateRoleCommand;
import kh.edu.istad.iam.domain.entity.Permission;
import kh.edu.istad.iam.domain.entity.Role;
import kh.edu.istad.iam.domain.entity.RolePermission;
import kh.edu.istad.iam.domain.exception.ConflictDomainException;
import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.mapper.IamMapper;
import kh.edu.istad.iam.domain.port.out.CurrentActorProvider;
import kh.edu.istad.iam.domain.port.out.PermissionRepository;
import kh.edu.istad.iam.domain.port.out.RoleRepository;
import kh.edu.istad.iam.domain.result.RoleResult;
import kh.edu.istad.iam.domain.valueobject.RoleId;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Set;
import java.util.TreeSet;

@Service
public class UpdateRoleUseCase {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final CurrentActorProvider currentActorProvider;
    private final IamMapper iamMapper;

    public UpdateRoleUseCase(
            RoleRepository roleRepository,
            CurrentActorProvider currentActorProvider
    ) {
        this(roleRepository, null, currentActorProvider);
    }

    public UpdateRoleUseCase(
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            CurrentActorProvider currentActorProvider
    ) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.currentActorProvider = currentActorProvider;
        this.iamMapper = IamMapper.INSTANCE;
    }

    public RoleResult execute(UpdateRoleCommand command) {

        if (command == null) {
            throw new IllegalArgumentException("Update role command is required");
        }

        if (command.roleId() == null) {
            throw new IllegalArgumentException("Role ID is required");
        }

        if (command.name() == null || command.name().isBlank()) {
            throw new IllegalArgumentException("Role name is required");
        }

        RoleId roleId = new RoleId(command.roleId());
        String name = command.name().trim().toUpperCase();

        Role role = roleRepository.findById(roleId)
                .orElseThrow(() ->
                        new NotFoundDomainException("Role not found: " + command.roleId()));

        if (!role.getName().equals(name)
                && roleRepository.existsByName(name)) {
            throw new ConflictDomainException("Role name already exists: " + name);
        }

        String actor = currentActorProvider.getCurrentActor();

        role.updateDetails(name, command.description(), actor);

        Role savedRole = roleRepository.save(role);

        Set<String> permissionNames = new TreeSet<>();
        if (permissionRepository != null) {
            Instant now = Instant.now();
            for (RolePermission rp : savedRole.getPermissions()) {
                if (!rp.isActive()) continue;
                if (rp.getExpiresAt() != null && !rp.getExpiresAt().isAfter(now)) continue;
                Permission p = permissionRepository.findById(rp.getPermissionId()).orElse(null);
                if (p != null && p.isActive()) {
                    permissionNames.add(p.getName());
                }
            }
        }

        return iamMapper.toRoleResult(savedRole, permissionNames);
    }
}