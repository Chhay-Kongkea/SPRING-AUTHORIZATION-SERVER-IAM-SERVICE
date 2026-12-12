package kh.edu.istad.iam;

import kh.edu.istad.iam.domain.usecase.GetClientDisplayNameUseCase;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Arrays;

@Controller
public class SpaFallbackController {
    private final GetClientDisplayNameUseCase clientDisplayName;

    public SpaFallbackController(GetClientDisplayNameUseCase clientDisplayName) {
        this.clientDisplayName = clientDisplayName;
    }

    @GetMapping({"/", "/login", "/register", "/dashboard", "/profile", "/security", "/activity", "/deactivation", "/linked-accounts", "/connected-apps", "/telegram/email", "/telegram/verification-sent", "/admin/users", "/admin/roles", "/admin/permissions", "/admin/clients", "/social/callback", "/oidc/callback"})
    public String spa() {
        return "forward:/index.html";
    }

    @GetMapping("/oauth2/consent")
    public String consent(Model model, @RequestParam("client_id") String clientId,
                          @RequestParam("scope") String scope, @RequestParam("state") String state) {
        model.addAttribute("clientId", clientId);
        model.addAttribute("clientName", clientDisplayName.execute(clientId));
        model.addAttribute("state", state);
        model.addAttribute("scopes", Arrays.stream(scope.trim().split("\\s+")).filter(value -> !value.isBlank()).toList());
        return "consent";
    }
}
