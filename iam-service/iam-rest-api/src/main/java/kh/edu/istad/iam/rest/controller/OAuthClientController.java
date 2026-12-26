package kh.edu.istad.iam.rest.controller;

import jakarta.validation.Valid;
import kh.edu.istad.iam.domain.command.SaveOAuthClientCommand;
import kh.edu.istad.iam.domain.exception.NotFoundDomainException;
import kh.edu.istad.iam.domain.port.out.CurrentActorProvider;
import kh.edu.istad.iam.domain.port.out.OAuthClientRepository;
import kh.edu.istad.iam.domain.result.OAuthClientResult;
import kh.edu.istad.iam.domain.result.RotatedClientSecretResult;
import kh.edu.istad.iam.rest.dto.request.OAuthClientRequest;
import kh.edu.istad.iam.rest.dto.response.OAuthClientResponse;
import kh.edu.istad.iam.rest.support.RequestAuditSupport;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/clients")
@PreAuthorize("hasRole('ADMIN')")
public class OAuthClientController {

    private final OAuthClientRepository repository;
    private final CurrentActorProvider actorProvider;
    private final RequestAuditSupport audit;

    public OAuthClientController(
            OAuthClientRepository repository,
            CurrentActorProvider actorProvider,
            RequestAuditSupport audit
    ) {
        this.repository = repository;
        this.actorProvider = actorProvider;
        this.audit = audit;
    }

    @GetMapping
    public List<OAuthClientResponse> list(
            @RequestParam(name = "search", required = false) String search,
            @RequestParam(name = "enabled", required = false) Boolean enabled
    ) {
        return repository.findAll(search, enabled).stream()
                .map(OAuthClientResponse::from)
                .toList();
    }

    @GetMapping("/{clientId}")
    public OAuthClientResponse get(@PathVariable("clientId") String clientId) {
        return repository.findByClientId(clientId)
                .map(OAuthClientResponse::from)
                .orElseThrow(() -> new NotFoundDomainException("OAuth2 client not found: " + clientId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OAuthClientResponse create(@Valid @RequestBody OAuthClientRequest request) {
        OAuthClientResult created = repository.create(toCommand(request.clientId(), request), actorProvider.getCurrentActor());
        audit.record("OAUTH_CLIENT_CREATED", "OAUTH_CLIENT", created.clientId(), created.clientName(),
                "SUCCESS", Map.of("grantTypes", String.join(",", created.grantTypes()),
                        "authMethods", String.join(",", created.authenticationMethods())));
        return OAuthClientResponse.from(created);
    }

    @PutMapping("/{clientId}")
    public OAuthClientResponse update(
            @PathVariable("clientId") String clientId,
            @Valid @RequestBody OAuthClientRequest request
    ) {
        OAuthClientResult updated = repository.update(clientId, toCommand(clientId, request), actorProvider.getCurrentActor());
        audit.record("OAUTH_CLIENT_UPDATED", "OAUTH_CLIENT", updated.clientId(), updated.clientName(),
                "SUCCESS", Map.of("enabled", updated.enabled(),
                        "requireProofKey", updated.requireProofKey()));
        return OAuthClientResponse.from(updated);
    }

    @PostMapping("/{clientId}/rotate-secret")
    public RotatedClientSecretResult rotateSecret(@PathVariable("clientId") String clientId) {
        RotatedClientSecretResult rotated = repository.rotateSecret(clientId, actorProvider.getCurrentActor());
        audit.record("OAUTH_CLIENT_SECRET_ROTATED", "OAUTH_CLIENT", clientId, null, "SUCCESS", Map.of());
        return rotated;
    }

    @PostMapping("/{clientId}/enable")
    public OAuthClientResponse enable(@PathVariable("clientId") String clientId) {
        OAuthClientResult updated = repository.setEnabled(clientId, true, actorProvider.getCurrentActor());
        audit.record("OAUTH_CLIENT_ENABLED", "OAUTH_CLIENT", clientId, updated.clientName(), "SUCCESS", Map.of());
        return OAuthClientResponse.from(updated);
    }

    @PostMapping("/{clientId}/disable")
    public OAuthClientResponse disable(@PathVariable("clientId") String clientId) {
        OAuthClientResult updated = repository.setEnabled(clientId, false, actorProvider.getCurrentActor());
        audit.record("OAUTH_CLIENT_DISABLED", "OAUTH_CLIENT", clientId, updated.clientName(), "SUCCESS", Map.of());
        return OAuthClientResponse.from(updated);
    }

    @DeleteMapping("/{clientId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("clientId") String clientId) {
        repository.deleteByClientId(clientId);
        audit.record("OAUTH_CLIENT_DELETED", "OAUTH_CLIENT", clientId, null, "SUCCESS", Map.of());
    }

    private static SaveOAuthClientCommand toCommand(String clientId, OAuthClientRequest request) {
        return new SaveOAuthClientCommand(
                clientId,
                request.clientName(),
                request.description(),
                request.clientSecret(),
                request.enabled(),
                request.authenticationMethods(),
                request.grantTypes(),
                request.redirectUris(),
                request.postLogoutRedirectUris(),
                request.scopes(),
                request.requireProofKey(),
                request.requireAuthorizationConsent(),
                request.accessTokenTtlSeconds(),
                request.refreshTokenTtlSeconds()
        );
    }
}
