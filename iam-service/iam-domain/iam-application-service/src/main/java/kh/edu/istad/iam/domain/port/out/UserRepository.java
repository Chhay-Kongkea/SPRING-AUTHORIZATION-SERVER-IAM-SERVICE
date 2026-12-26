package kh.edu.istad.iam.domain.port.out;

import kh.edu.istad.iam.domain.command.PageQuery;
import kh.edu.istad.iam.domain.entity.User;
import kh.edu.istad.iam.domain.result.PageResult;
import kh.edu.istad.iam.domain.result.UserSummaryResult;
import kh.edu.istad.iam.domain.valueobject.UserId;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository {

    record ActiveRoleRef(UUID uuid, String name) {}

    User save(User user);

    Optional<User> findById(UserId userId);

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    PageResult<UserSummaryResult> findAll(PageQuery query);

    default PageResult<UserSummaryResult> findAll(PageQuery query, String search, Boolean enabled) {
        return findAll(query);
    }

    default Map<UUID, List<ActiveRoleRef>> findActiveRolesByUserIds(Collection<UUID> userIds) {
        return Map.of();
    }
}
