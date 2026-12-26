package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.command.RevokePermissionFromUserCommand;
import kh.edu.istad.iam.domain.entity.Permission;
import kh.edu.istad.iam.domain.entity.User;
import kh.edu.istad.iam.domain.exception.ForbiddenDomainException;
import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.port.out.CurrentActorProvider;
import kh.edu.istad.iam.domain.port.out.PermissionRepository;
import kh.edu.istad.iam.domain.port.out.UserRepository;
import kh.edu.istad.iam.domain.valueobject.PermissionId;
import kh.edu.istad.iam.domain.valueobject.UserId;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class RevokePermissionFromUserUseCase {

    private final UserRepository userRepository;
    private final PermissionRepository permissionRepository;
    private final CurrentActorProvider currentActorProvider;

    public RevokePermissionFromUserUseCase(
            UserRepository userRepository,
            CurrentActorProvider currentActorProvider
    ) {
        this(userRepository, null, currentActorProvider);
    }

    public RevokePermissionFromUserUseCase(
            UserRepository userRepository,
            PermissionRepository permissionRepository,
            CurrentActorProvider currentActorProvider
    ) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.permissionRepository = permissionRepository;
        this.currentActorProvider = Objects.requireNonNull(currentActorProvider);
    }

    public void execute(RevokePermissionFromUserCommand command) {
        Objects.requireNonNull(command, "Command cannot be null");
        Objects.requireNonNull(command.userId(), "User ID cannot be null");
        Objects.requireNonNull(command.permissionId(), "Permission ID cannot be null");
        Objects.requireNonNull(command.effect(), "Permission effect cannot be null");

        if (command.reason() == null || command.reason().isBlank()) {
            throw new IllegalArgumentException("Reason cannot be blank");
        }
        if (command.reason().length() > 255) {
            throw new IllegalArgumentException("Reason cannot exceed 255 characters");
        }

        User user = userRepository.findById(new UserId(command.userId()))
                .orElseThrow(() -> new NotFoundDomainException("User not found: " + command.userId()));

        boolean actorIsAdminOrSystem = currentActorProvider.isSystemActor()
                || currentActorProvider.hasAuthority("ROLE_ADMIN");
        if (!actorIsAdminOrSystem && permissionRepository != null) {
            Permission permission = permissionRepository.findById(new PermissionId(command.permissionId())).orElse(null);
            if (permission != null && !currentActorProvider.hasAuthority(permission.getName())) {
                throw new ForbiddenDomainException(
                        "Cannot revoke permission you do not hold: " + permission.getName());
            }
        }

        String actor = currentActorProvider.getCurrentActor();
        user.revokePermission(
                new PermissionId(command.permissionId()),
                command.effect(),
                actor,
                command.reason().trim()
        );
        userRepository.save(user);
    }
}
