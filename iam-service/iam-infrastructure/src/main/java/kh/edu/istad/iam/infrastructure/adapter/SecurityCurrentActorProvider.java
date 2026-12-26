package kh.edu.istad.iam.infrastructure.adapter;

import kh.edu.istad.iam.domain.port.out.CurrentActorProvider;
import org.springframework.security.core.Authentication;
import kh.edu.istad.iam.infrastructure.security.IamPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityCurrentActorProvider implements CurrentActorProvider {
    @Override
    public String getCurrentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "system";
        }
        if (authentication.getPrincipal() instanceof IamPrincipal principal) {
            return principal.userId().toString();
        }
        return authentication.getName();
    }

    @Override
    public String getCurrentActorUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "system";
        }
        if (authentication.getPrincipal() instanceof IamPrincipal principal) {
            return principal.getUsername();
        }
        return authentication.getName();
    }

    @Override
    public boolean hasAuthority(String authority) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return true;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> authority.equals(a.getAuthority()));
    }

    @Override
    public boolean isSystemActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal());
    }
}
