package kh.edu.istad.iam.infrastructure.session;

import kh.edu.istad.iam.domain.port.out.AuthorizationGrantRevoker;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.stereotype.Component;

@Component
public class JdbcAuthorizationGrantRevoker implements AuthorizationGrantRevoker {
    private final OAuth2AuthorizationService authorizations;

    public JdbcAuthorizationGrantRevoker(OAuth2AuthorizationService authorizations) {
        this.authorizations = authorizations;
    }

    @Override
    public void revoke(String authorizationId) {
        if (authorizationId == null || authorizationId.isBlank()) return;
        var authorization = authorizations.findById(authorizationId);
        if (authorization != null) authorizations.remove(authorization);
    }
}
