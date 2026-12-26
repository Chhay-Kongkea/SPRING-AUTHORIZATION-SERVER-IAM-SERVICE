package kh.edu.istad.iam.rest.dto.response;

import java.util.List;
import java.util.UUID;

public record UserSummaryResponse(
        UUID uuid,
        String username,
        String email,
        String name,
        boolean enabled,
        boolean locked,
        List<UserResponse.RoleRef> roles) {
    public UserSummaryResponse(UUID uuid, String username, String email, String name, boolean enabled, boolean locked) {
        this(uuid, username, email, name, enabled, locked, List.of());
    }
}
