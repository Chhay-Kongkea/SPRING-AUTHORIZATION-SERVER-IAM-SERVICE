package kh.edu.istad.iam.rest.controller;

import jakarta.validation.Valid;
import kh.edu.istad.iam.rest.dto.request.ClientRequest;
import kh.edu.istad.iam.rest.dto.response.ClientResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/clients")
@PreAuthorize("hasRole('ADMIN')")
public class ClientController {
    private final JdbcTemplate jdbc;
    private final RegisteredClientRepository clients;
    private final PasswordEncoder passwordEncoder;

    public ClientController(JdbcTemplate jdbc, RegisteredClientRepository clients, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.clients = clients;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public List<ClientResponse> list() {
        return jdbc.query("""
                SELECT id, client_id, client_name, redirect_uris,
                       post_logout_redirect_uris, authorization_grant_types,
                       scopes, client_authentication_methods
                FROM oauth2_registered_client ORDER BY client_name
                """, (rs, row) -> new ClientResponse(
                rs.getString("id"), rs.getString("client_id"), rs.getString("client_name"),
                split(rs.getString("redirect_uris")), split(rs.getString("post_logout_redirect_uris")),
                split(rs.getString("authorization_grant_types")), split(rs.getString("scopes")),
                first(split(rs.getString("client_authentication_methods")))));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClientResponse create(@Valid @RequestBody ClientRequest request) {
        if (clients.findByClientId(request.clientId()) != null) {
            throw new IllegalArgumentException("Client ID already exists");
        }
        RegisteredClient client = build(request, UUID.randomUUID().toString());
        clients.save(client);
        return find(client.getClientId());
    }

    @PutMapping("/{clientId}")
    public ClientResponse update(@PathVariable String clientId, @Valid @RequestBody ClientRequest request) {
        RegisteredClient existing = required(clientId);
        RegisteredClient.Builder builder = RegisteredClient.from(build(request, existing.getId()));
        if (request.clientSecret() == null || request.clientSecret().isBlank()) {
            builder.clientSecret(existing.getClientSecret());
        }
        clients.save(builder.clientId(clientId).build());
        return find(clientId);
    }

    @DeleteMapping("/{clientId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String clientId) {
        required(clientId);
        jdbc.update("DELETE FROM oauth2_authorization_consent WHERE registered_client_id = (SELECT id FROM oauth2_registered_client WHERE client_id = ?)", clientId);
        jdbc.update("DELETE FROM oauth2_authorization WHERE registered_client_id = (SELECT id FROM oauth2_registered_client WHERE client_id = ?)", clientId);
        jdbc.update("DELETE FROM oauth2_registered_client WHERE client_id = ?", clientId);
    }

    private RegisteredClient build(ClientRequest request, String id) {
        RegisteredClient.Builder builder = RegisteredClient.withId(id)
                .clientId(request.clientId())
                .clientName(request.clientName())
                .clientAuthenticationMethod(method(request.authenticationMethod()))
                .authorizationGrantTypes(grants -> grants.addAll(types(request.grantTypes())))
                .redirectUris(uris -> uris.addAll(values(request.redirectUris())))
                .postLogoutRedirectUris(uris -> uris.addAll(values(request.postLogoutRedirectUris())))
                .scopes(scopes -> scopes.addAll(values(request.scopes())))
                .clientSettings(ClientSettings.builder().requireProofKey(true).build());
        if (request.clientSecret() != null && !request.clientSecret().isBlank()) {
            builder.clientSecret(passwordEncoder.encode(request.clientSecret()));
        }
        return builder.build();
    }

    private RegisteredClient required(String clientId) {
        RegisteredClient client = clients.findByClientId(clientId);
        if (client == null) throw new IllegalArgumentException("OAuth client not found");
        return client;
    }

    private ClientResponse find(String clientId) {
        return list().stream().filter(client -> client.clientId().equals(clientId)).findFirst()
                .orElseThrow(() -> new IllegalStateException("OAuth client was not persisted"));
    }

    private static ClientAuthenticationMethod method(String value) {
        return "none".equalsIgnoreCase(value) ? ClientAuthenticationMethod.NONE : ClientAuthenticationMethod.CLIENT_SECRET_BASIC;
    }

    private static List<AuthorizationGrantType> types(List<String> values) {
        return values.stream().map(v -> switch (v) {
            case "authorization_code" -> AuthorizationGrantType.AUTHORIZATION_CODE;
            case "refresh_token" -> AuthorizationGrantType.REFRESH_TOKEN;
            case "client_credentials" -> AuthorizationGrantType.CLIENT_CREDENTIALS;
            default -> new AuthorizationGrantType(v);
        }).toList();
    }

    private static List<String> values(List<String> values) {
        return values == null ? List.of() : values;
    }

    private static List<String> split(String value) {
        return value == null || value.isBlank() ? List.of() : Arrays.stream(value.split(",")).map(String::trim).filter(item -> !item.isBlank()).toList();
    }

    private static String first(List<String> values) {
        return values.isEmpty() ? "none" : values.getFirst();
    }
}
