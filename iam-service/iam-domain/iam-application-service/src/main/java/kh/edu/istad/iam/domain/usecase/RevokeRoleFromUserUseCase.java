package kh.edu.istad.iam.domain.usecase;

import kh.edu.istad.iam.domain.command.RevokeRoleFromUserCommand;
import kh.edu.istad.iam.domain.entity.Role;
import kh.edu.istad.iam.domain.entity.User;
import kh.edu.istad.iam.domain.exception.ConflictDomainException;
import kh.edu.istad.iam.domain.exception.ForbiddenDomainException;
import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.port.out.CurrentActorProvider;
import kh.edu.istad.iam.domain.port.out.RoleRepository;
import kh.edu.istad.iam.domain.port.out.UserRepository;
import kh.edu.istad.iam.domain.valueobject.RoleId;
import kh.edu.istad.iam.domain.valueobject.UserId;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class RevokeRoleFromUserUseCase {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CurrentActorProvider currentActorProvider;

    public RevokeRoleFromUserUseCase(
            UserRepository userRepository,
            CurrentActorProvider currentActorProvider
    ) {
        this(userRepository, null, currentActorProvider);
    }

    public RevokeRoleFromUserUseCase(
            UserRepository userRepository,
            RoleRepository roleRepository,
            CurrentActorProvider currentActorProvider
    ) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.roleRepository = roleRepository;
        this.currentActorProvider = Objects.requireNonNull(currentActorProvider);
    }

    public void execute(RevokeRoleFromUserCommand command) {
        Objects.requireNonNull(command, "Command cannot be null");
        Objects.requireNonNull(command.userId(), "User ID cannot be null");
        Objects.requireNonNull(command.roleId(), "Role ID cannot be null");

        User user = userRepository.findById(new UserId(command.userId()))
                .orElseThrow(() -> new NotFoundDomainException("User not found: " + command.userId()));

        String actor = currentActorProvider.getCurrentActor();
        boolean actorIsAdminOrSystem = currentActorProvider.isSystemActor()
                || currentActorProvider.hasAuthority("ROLE_ADMIN");

        if (roleRepository != null) {
            Role role = roleRepository.findById(new RoleId(command.roleId())).orElse(null);
            if (role != null) {
                boolean isAdminRole = "ADMIN".equalsIgnoreCase(role.getName());
                if (!actorIsAdminOrSystem && (role.isSystem() || isAdminRole)) {
                    throw new ForbiddenDomainException(
                            "Only administrators can revoke privileged or system role: " + role.getName());
                }
                if (isAdminRole && command.userId().toString().equals(actor)) {
                    throw new ConflictDomainException("Administrators cannot revoke their own ADMIN role");
                }
            }
        }

        user.revokeRole(new RoleId(command.roleId()), actor, command.reason());
        userRepository.save(user);
    }
}
