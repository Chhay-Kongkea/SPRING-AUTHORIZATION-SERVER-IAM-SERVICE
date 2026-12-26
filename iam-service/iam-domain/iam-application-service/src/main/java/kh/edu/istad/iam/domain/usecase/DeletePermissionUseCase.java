package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.entity.Permission;
import kh.edu.istad.iam.domain.exception.ConflictDomainException;
import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.port.out.CurrentActorProvider;
import kh.edu.istad.iam.domain.port.out.PermissionRepository;
import kh.edu.istad.iam.domain.valueobject.PermissionId;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class DeletePermissionUseCase {

    private final PermissionRepository permissionRepository;
    private final CurrentActorProvider currentActorProvider;

    public DeletePermissionUseCase(
            PermissionRepository permissionRepository,
            CurrentActorProvider currentActorProvider
    ) {
        this.permissionRepository = permissionRepository;
        this.currentActorProvider = currentActorProvider;
    }

    public void execute(UUID permissionUuid) {

        if (permissionUuid == null) {
            throw new IllegalArgumentException("Permission ID is required");
        }

        Permission permission = permissionRepository
                .findById(new PermissionId(permissionUuid))
                .orElseThrow(() ->
                        new NotFoundDomainException("Permission not found: " + permissionUuid));

        if (permission.isSystem()) {
            throw new ConflictDomainException("System permission cannot be deleted: " + permission.getName());
        }

        long activeAssignments = permissionRepository.countActiveAssignments(permission.getId());
        if (activeAssignments > 0) {
            throw new ConflictDomainException(
                    "Cannot delete permission " + permission.getName() + " while it has "
                            + activeAssignments + " active role/user assignment(s)");
        }

        String actor = currentActorProvider.getCurrentActor();

        permission.softDelete(actor);

        permissionRepository.save(permission);
    }
}