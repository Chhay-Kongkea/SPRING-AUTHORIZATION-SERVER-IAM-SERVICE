package kh.edu.istad.iam.rest.controller;

import kh.edu.istad.iam.domain.command.PageQuery;
import kh.edu.istad.iam.domain.command.CreateUserCommand;
import kh.edu.istad.iam.domain.command.UpdateUserProfileCommand;
import kh.edu.istad.iam.domain.result.PageResult;
import kh.edu.istad.iam.domain.result.UserResult;
import kh.edu.istad.iam.domain.result.UserSummaryResult;
import kh.edu.istad.iam.domain.usecase.*;
import kh.edu.istad.iam.rest.dto.request.CreateUserRequest;
import jakarta.validation.Valid;
import kh.edu.istad.iam.rest.dto.request.UpdateUserProfileRequest;
import kh.edu.istad.iam.rest.dto.response.PageResponse;
import kh.edu.istad.iam.rest.dto.response.UserResponse;
import kh.edu.istad.iam.rest.dto.response.UserSummaryResponse;
import kh.edu.istad.iam.rest.support.ResponseMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final CreateUserUseCase createUser;
    private final GetUserUseCase getUser;
    private final ListUsersUseCase listUsers;
    private final DeleteUserUseCase deleteUser;
    private final GetUserAuthoritiesUseCase getAuthorities;
    private final UpdateUserProfileUseCase updateProfile;

    public UserController(
            CreateUserUseCase createUser,
            GetUserUseCase getUser,
            ListUsersUseCase listUsers,
            DeleteUserUseCase deleteUser,
            GetUserAuthoritiesUseCase getAuthorities,
            UpdateUserProfileUseCase updateProfile
    ) {
        this.createUser = createUser;
        this.getUser = getUser;
        this.listUsers = listUsers;
        this.deleteUser = deleteUser;
        this.getAuthorities = getAuthorities;
        this.updateProfile = updateProfile;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('user:create')")
    public Object create(@Valid @RequestBody CreateUserRequest request) {
        UserResult result = createUser.execute(new CreateUserCommand(
                request.roleUuids(),
                request.username(),
                request.email(),
                request.password(),
                request.givenName(),
                request.familyName(),
                false,
                request.middleName(),
                request.nickname(),
                request.gender(),
                request.birthdate(),
                request.profileUrl(),
                request.pictureUrl(),
                request.websiteUrl(),
                request.zoneinfo(),
                request.locale(),
                request.phoneNumber(),
                request.address() == null ? null : request.address().streetAddress(),
                request.address() == null ? null : request.address().locality(),
                request.address() == null ? null : request.address().region(),
                request.address() == null ? null : request.address().postalCode(),
                request.address() == null ? null : request.address().country()
        ));

        return toResponse(getUser.execute(result.id().value()));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('user:read')")
    public PageResponse<UserSummaryResponse> list(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", defaultValue = "createdAt") String sort,
            @RequestParam(name = "direction", defaultValue = "DESC")
            PageQuery.SortDirection direction,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean enabled
    ) {
        return PageResponse.from(listUsers.execute(new PageQuery(page, size, sort, direction), search, enabled),
                ResponseMapper::userSummary);
    }

    @PatchMapping("/{uuid}")
    @PreAuthorize("hasAuthority('user:update')")
    public UserResponse update(
            @PathVariable("uuid") UUID uuid,
            @Valid @RequestBody UpdateUserProfileRequest request
    ) {
        UserResult updated = updateProfile.execute(toCommand(uuid, request));
        return ResponseMapper.user(updated, getAuthorities.execute(uuid));
    }

    @GetMapping("/{uuid}")
    @PreAuthorize("hasAuthority('user:read')")
    public Map<String, Object> get(@PathVariable("uuid") UUID uuid) {
        return toResponse(getUser.execute(uuid));
    }

    private Map<String, Object> toResponse(UserResult result) {
        var authorities = getAuthorities.execute(result.id().value());

        return Map.of(
                "uuid", result.id().value(),
                "username", result.username(),
                "email", result.email(),
                "emailVerified", result.emailVerified(),
                "name", result.givenName() + " " + result.familyName(),
                "locale", result.locale(),
                "enabled", result.enabled(),
                "roles", authorities.roles(),
                "createdAt", result.createdAt(),
                "updatedAt", result.updatedAt()
        );
    }

    @GetMapping("/{uuid}/authorities")
    @PreAuthorize("hasAuthority('user:read')")
    public Object authorities(@PathVariable("uuid") UUID uuid) {
        return getAuthorities.execute(uuid);
    }

    @DeleteMapping("/{uuid}")
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('user:delete')")
    public void delete(@PathVariable("uuid") UUID uuid) {
        deleteUser.execute(uuid);
    }


    static UpdateUserProfileCommand toCommand(UUID userId, UpdateUserProfileRequest r) {
        var a = r.address();
        return new UpdateUserProfileCommand(userId, r.givenName(), r.familyName(), r.middleName(), r.nickname(),
                r.gender(), r.birthdate(), r.profileUrl(), r.pictureUrl(), r.websiteUrl(), r.zoneinfo(),
                r.locale(), r.phoneNumber(),
                a == null ? null : a.streetAddress(), a == null ? null : a.locality(),
                a == null ? null : a.region(), a == null ? null : a.postalCode(),
                a == null ? null : a.country());
    }
}
