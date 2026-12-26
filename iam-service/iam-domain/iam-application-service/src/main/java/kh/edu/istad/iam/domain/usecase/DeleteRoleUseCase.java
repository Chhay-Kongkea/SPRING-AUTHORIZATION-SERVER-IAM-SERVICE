package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.entity.Role;
import kh.edu.istad.iam.domain.exception.ConflictDomainException;
import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.port.out.CurrentActorProvider;
import kh.edu.istad.iam.domain.port.out.RoleRepository;
import kh.edu.istad.iam.domain.valueobject.RoleId;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class DeleteRoleUseCase {

    private final RoleRepository roleRepository;
    private final CurrentActorProvider currentActorProvider;

    public DeleteRoleUseCase(
            RoleRepository roleRepository,
            CurrentActorProvider currentActorProvider
    ) {
        this.roleRepository = roleRepository;
        this.currentActorProvider = currentActorProvider;
    }

    public void execute(UUID roleUuid) {

        if (roleUuid == null) {
            throw new IllegalArgumentException("Role ID is required");
        }

        Role role = roleRepository.findById(new RoleId(roleUuid))
                .orElseThrow(() ->
                        new NotFoundDomainException("Role not found: " + roleUuid));

        if (role.isSystem()) {
            throw new ConflictDomainException("System role cannot be deleted: " + role.getName());
        }

        long assignedUsers = roleRepository.countActiveUsers(role.getId());
        if (assignedUsers > 0) {
            throw new ConflictDomainException(
                    "Cannot delete role " + role.getName() + " while it is assigned to "
                            + assignedUsers + " active user(s)");
        }

        String actor = currentActorProvider.getCurrentActor();

        role.softDelete(actor);

        roleRepository.save(role);
    }
}