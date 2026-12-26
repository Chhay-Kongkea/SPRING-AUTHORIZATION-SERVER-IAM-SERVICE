package kh.edu.istad.iam;

import kh.edu.istad.iam.domain.command.*;
import kh.edu.istad.iam.domain.entity.Permission;
import kh.edu.istad.iam.domain.entity.Role;
import kh.edu.istad.iam.domain.entity.User;
import kh.edu.istad.iam.domain.exception.ConflictDomainException;
import kh.edu.istad.iam.domain.exception.ForbiddenDomainException;
import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.port.out.*;
import kh.edu.istad.iam.domain.result.AuditLogResult;
import kh.edu.istad.iam.domain.result.SecuritySessionResult;
import kh.edu.istad.iam.domain.result.SystemSettingResult;
import kh.edu.istad.iam.domain.usecase.*;
import kh.edu.istad.iam.domain.valueobject.PermissionEffect;
import kh.edu.istad.iam.domain.valueobject.PermissionId;
import kh.edu.istad.iam.domain.valueobject.RoleId;
import kh.edu.istad.iam.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class Phase5ManagementTest {

    @Test
    void deleteRoleBlockedWhenAssignedToActiveUsers() {
        RoleRepository roles = mock(RoleRepository.class);
        CurrentActorProvider actor = mock(CurrentActorProvider.class);
        Role customRole = new Role(RoleId.generate(), "REVIEWER", "desc", false, "system");
        when(roles.findById(customRole.getId())).thenReturn(Optional.of(customRole));
        when(roles.countActiveUsers(customRole.getId())).thenReturn(2L);

        assertThrows(ConflictDomainException.class,
                () -> new DeleteRoleUseCase(roles, actor).execute(customRole.getId().value()));
        verify(roles, never()).save(any());
    }

    @Test
    void deletePermissionBlockedWhenAssigned() {
        PermissionRepository permissions = mock(PermissionRepository.class);
        CurrentActorProvider actor = mock(CurrentActorProvider.class);
        Permission perm = new Permission(PermissionId.generate(), "report", "export", "desc", false, "system");
        when(permissions.findById(perm.getId())).thenReturn(Optional.of(perm));
        when(permissions.countActiveAssignments(perm.getId())).thenReturn(1L);

        assertThrows(ConflictDomainException.class,
                () -> new DeletePermissionUseCase(permissions, actor).execute(perm.getId().value()));
        verify(permissions, never()).save(any());
    }

    @Test
    void duplicatePermissionThrowsConflict() {
        PermissionRepository permissions = mock(PermissionRepository.class);
        CurrentActorProvider actor = mock(CurrentActorProvider.class);
        when(permissions.existsByName("report:export")).thenReturn(true);

        assertThrows(ConflictDomainException.class,
                () -> new CreatePermissionUseCase(permissions, actor)
                        .execute(new CreatePermissionCommand("report", "export", "Duplicate")));
    }

    @Test
    void nonAdminCannotAssignAdminRole() {
        UserRepository users = mock(UserRepository.class);
        RoleRepository roles = mock(RoleRepository.class);
        PermissionRepository permissions = mock(PermissionRepository.class);
        CurrentActorProvider actor = mock(CurrentActorProvider.class);

        User target = createUser("bob");
        Role adminRole = new Role(RoleId.generate(), "ADMIN", "System admin", true, "system");
        when(users.findById(target.getId())).thenReturn(Optional.of(target));
        when(roles.findById(adminRole.getId())).thenReturn(Optional.of(adminRole));
        when(actor.getCurrentActor()).thenReturn(UUID.randomUUID().toString());
        when(actor.isSystemActor()).thenReturn(false);
        when(actor.hasAuthority("ROLE_ADMIN")).thenReturn(false);

        assertThrows(ForbiddenDomainException.class,
                () -> new AssignRolesToUserUseCase(users, roles, permissions, actor)
                        .execute(new AssignRolesToUserCommand(
                                target.getId().value(), List.of(adminRole.getId().value()), null, "escalate")));
        verify(users, never()).save(any());
    }

    @Test
    void nonAdminCannotGrantPermissionTheyDoNotHold() {
        UserRepository users = mock(UserRepository.class);
        PermissionRepository permissions = mock(PermissionRepository.class);
        CurrentActorProvider actor = mock(CurrentActorProvider.class);

        User target = createUser("alice");
        Permission perm = new Permission(PermissionId.generate(), "user", "delete", "Delete users", true, "system");
        when(users.findById(target.getId())).thenReturn(Optional.of(target));
        when(permissions.findById(perm.getId())).thenReturn(Optional.of(perm));
        when(actor.getCurrentActor()).thenReturn(UUID.randomUUID().toString());
        when(actor.isSystemActor()).thenReturn(false);
        when(actor.hasAuthority("ROLE_ADMIN")).thenReturn(false);
        when(actor.hasAuthority("user:delete")).thenReturn(false);

        assertThrows(ForbiddenDomainException.class,
                () -> new GrantPermissionsToUserUseCase(users, permissions, actor)
                        .execute(new GrantPermissionsToUserCommand(
                                target.getId().value(), List.of(perm.getId().value()),
                                PermissionEffect.GRANT, null, "escalate")));
    }

    @Test
    void adminCannotRevokeOwnAdminRole() {
        UserRepository users = mock(UserRepository.class);
        RoleRepository roles = mock(RoleRepository.class);
        CurrentActorProvider actor = mock(CurrentActorProvider.class);

        User admin = createUser("root");
        Role adminRole = new Role(RoleId.generate(), "ADMIN", "System admin", true, "system");
        admin.assignRole(adminRole.getId(), "system", null, "seed");
        when(users.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(roles.findById(adminRole.getId())).thenReturn(Optional.of(adminRole));
        when(actor.getCurrentActor()).thenReturn(admin.getId().value().toString());
        when(actor.isSystemActor()).thenReturn(false);
        when(actor.hasAuthority("ROLE_ADMIN")).thenReturn(true);

        assertThrows(ConflictDomainException.class,
                () -> new RevokeRoleFromUserUseCase(users, roles, actor)
                        .execute(new RevokeRoleFromUserCommand(
                                admin.getId().value(), adminRole.getId().value(), "mistake")));
    }

    @Test
    void getUserAuthoritiesDistinguishesRoleDerivedAndDirectDeny() {
        UserRepository users = mock(UserRepository.class);
        RoleRepository roles = mock(RoleRepository.class);
        PermissionRepository permissions = mock(PermissionRepository.class);

        Permission read = new Permission(PermissionId.generate(), "user", "read", "", true, "system");
        Permission del = new Permission(PermissionId.generate(), "user", "delete", "", true, "system");
        Role role = new Role(RoleId.generate(), "MANAGER", "", false, "system");
        role.assignPermission(read.getId(), "system", null, "role grant");
        role.assignPermission(del.getId(), "system", null, "role grant");

        User user = createUser("carol");
        user.assignRole(role.getId(), "system", null, "assign");
        user.denyPermission(del.getId(), "system", null, "explicit deny");

        when(users.findById(user.getId())).thenReturn(Optional.of(user));
        when(roles.findById(role.getId())).thenReturn(Optional.of(role));
        when(permissions.findById(read.getId())).thenReturn(Optional.of(read));
        when(permissions.findById(del.getId())).thenReturn(Optional.of(del));

        var result = new GetUserAuthoritiesUseCase(users, roles, permissions).execute(user.getId().value());
        assertTrue(result.roleDerivedPermissions().contains("user:read"));
        assertTrue(result.roleDerivedPermissions().contains("user:delete"));
        assertTrue(result.permissions().contains("user:read"));
        assertFalse(result.permissions().contains("user:delete"));
        assertEquals(1, result.directPermissions().size());
        assertEquals(PermissionEffect.DENY, result.directPermissions().get(0).effect());
    }

    @Test
    void adminRevokeRejectsSessionFromDifferentUser() {
        SecuritySessionRepository sessions = mock(SecuritySessionRepository.class);
        AuthorizationGrantRevoker grants = mock(AuthorizationGrantRevoker.class);
        UUID sessionId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        Instant now = Instant.now();
        when(sessions.findById(sessionId)).thenReturn(Optional.of(new SecuritySessionResult(
                sessionId, ownerId, "grant-x", now, now, now.plusSeconds(300), "127.0.0.1", "ua", false, false
        )));

        assertThrows(NotFoundDomainException.class,
                () -> new RevokeSecuritySessionUseCase(sessions, grants).adminRevoke(otherUserId, sessionId));
        verify(sessions, never()).revoke(any(), any());
    }

    @Test
    void auditLogRedactsSensitiveMetadata() {
        AuditLogRepository repo = mock(AuditLogRepository.class);
        CurrentActorProvider actor = mock(CurrentActorProvider.class);
        when(actor.getCurrentActor()).thenReturn("admin-1");
        when(actor.getCurrentActorUsername()).thenReturn("admin");

        new AuditLogService(repo, actor).record(
                new RecordAuditLogCommand("USER_PASSWORD_RESET", "USER", "u-1", "bob", "SUCCESS",
                        Map.of("password", "super-secret", "clientSecret", "shh", "reason", "ticket-42")),
                "127.0.0.1", "JUnit"
        );

        ArgumentCaptor<AuditLogResult> captor = ArgumentCaptor.forClass(AuditLogResult.class);
        verify(repo).save(captor.capture());
        String meta = captor.getValue().metadata();
        assertFalse(meta.contains("super-secret"));
        assertFalse(meta.contains("shh"));
        assertTrue(meta.contains("[REDACTED]"));
        assertTrue(meta.contains("ticket-42"));
    }

    @Test
    void systemSettingsValidationEnforcesTypesAndBounds() {
        SystemSettingRepository repo = mock(SystemSettingRepository.class);
        when(repo.findByKey("security.max_failed_login_attempts")).thenReturn(Optional.of(
                new SystemSettingResult("security.max_failed_login_attempts", "security",
                        "Max failed", "desc", "INTEGER", "5", "5", Instant.now(), "system")));
        when(repo.findByKey("auth.default_locale")).thenReturn(Optional.of(
                new SystemSettingResult("auth.default_locale", "authentication",
                        "Locale", "desc", "LOCALE", "en", "en", Instant.now(), "system")));
        when(repo.update("auth.default_locale", "km", "admin")).thenReturn(
                new SystemSettingResult("auth.default_locale", "authentication",
                        "Locale", "desc", "LOCALE", "km", "en", Instant.now(), "admin"));

        SystemSettingsService service = new SystemSettingsService(repo);
        assertThrows(IllegalArgumentException.class,
                () -> service.update("security.max_failed_login_attempts", "99", "admin"));
        assertThrows(IllegalArgumentException.class,
                () -> service.update("auth.default_locale", "fr", "admin"));
        assertEquals("km", service.update("auth.default_locale", "km", "admin").value());
    }

    private static User createUser(String username) {
        return User.reconstitute(
                UserId.generate(), username, username + "@example.test", true,
                "hashed", "Test", "User", null, null, null, null, null, null, null, null,
                "en", null, false, null, null, null, null, null,
                true, true, true, true, 0, null, null,
                false, null, null, Instant.now(), "system", Instant.now(), "system", 0L,
                List.of(), List.of()
        );
    }
}
