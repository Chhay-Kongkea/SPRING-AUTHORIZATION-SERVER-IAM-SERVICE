package kh.edu.istad.iam.rest.controller;

import jakarta.validation.Valid;
import kh.edu.istad.iam.domain.command.RegisterUserCommand;
import kh.edu.istad.iam.domain.exception.ForbiddenDomainException;
import kh.edu.istad.iam.domain.result.UserResult;
import kh.edu.istad.iam.domain.usecase.RegisterUserUseCase;
import kh.edu.istad.iam.domain.usecase.SystemSettingsService;
import kh.edu.istad.iam.rest.dto.request.RegisterUserRequest;
import kh.edu.istad.iam.rest.support.RequestAuditSupport;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final RegisterUserUseCase registerUser;
    private final SystemSettingsService settingsService;
    private final RequestAuditSupport audit;

    public AuthController(RegisterUserUseCase registerUser,
                          SystemSettingsService settingsService,
                          RequestAuditSupport audit) {
        this.registerUser = registerUser;
        this.settingsService = settingsService;
        this.audit = audit;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> register(@Valid @RequestBody RegisterUserRequest request) {
        if (!settingsService.isRegistrationEnabled()) {
            throw new ForbiddenDomainException("Self-service registration is currently disabled by administrator policy");
        }
        if (!request.password().equals(request.confirmPassword())) {
            throw new IllegalArgumentException("Password confirmation does not match");
        }

        UserResult result = registerUser.execute(new RegisterUserCommand(
                request.username(),
                request.email(),
                request.password(),
                request.givenName(),
                request.familyName(),
                request.locale()
        ));

        audit.record("USER_REGISTERED", "USER", result.id().value().toString(), result.username(),
                "SUCCESS", Map.of("email", result.email()));

        return Map.of(
                "uuid", result.id().value(),
                "username", result.username(),
                "email", result.email(),
                "emailVerified", result.emailVerified(),
                "name", (result.givenName() + " " + result.familyName()).trim(),
                "enabled", result.enabled(),
                "createdAt", result.createdAt()
        );
    }
}
