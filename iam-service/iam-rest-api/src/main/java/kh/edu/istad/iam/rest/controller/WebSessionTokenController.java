package kh.edu.istad.iam.rest.controller;

import kh.edu.istad.iam.domain.usecase.CreateSecuritySessionUseCase;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import kh.edu.istad.iam.rest.dto.response.TokenResponse;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class WebSessionTokenController {
    private final JwtEncoder jwtEncoder;
    private final CreateSecuritySessionUseCase createSecuritySession;
    private final String issuer;

    public WebSessionTokenController(JwtEncoder jwtEncoder,
                                     CreateSecuritySessionUseCase createSecuritySession,
                                     @Value("${iam.issuer:http://localhost:9000}") String issuer) {
        this.jwtEncoder = jwtEncoder;
        this.createSecuritySession = createSecuritySession;
        this.issuer = issuer;
    }

    @GetMapping("/auth/session-token")
    public TokenResponse token(Authentication authentication, HttpServletRequest request) {
        String sessionId = (String) request.getSession(true).getAttribute("kh.edu.istad.iam.security-session-id");
        if (sessionId == null) {
            sessionId = createSecuritySession.execute(UUID.fromString(authentication.getName()),
                    request.getRemoteAddr(), request.getHeader("User-Agent")).toString();
            request.getSession(true).setAttribute("kh.edu.istad.iam.security-session-id", sessionId);
        }
        long expiresIn = 900;
        Instant now = Instant.now();
        List<String> authorities = authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).sorted().toList();
        String scope = "openid profile email phone address";
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer(issuer).subject(authentication.getName())
                .audience(List.of("iam-react")).issuedAt(now).expiresAt(now.plusSeconds(expiresIn))
                .id(UUID.randomUUID().toString()).claim("scope", scope).claim("sid", sessionId)
                .claim("authorities", authorities)
                .claim("roles", authorities.stream().filter(value -> value.startsWith("ROLE_")).map(value -> value.substring(5)).toList())
                .claim("permissions", authorities.stream().filter(value -> !value.startsWith("ROLE_")).toList()).build();
        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
        Map<String, Object> user = Map.of("sub", authentication.getName(), "preferred_username", authentication.getName(),
                "authorities", authorities,
                "roles", authorities.stream().filter(value -> value.startsWith("ROLE_")).map(value -> value.substring(5)).toList(),
                "permissions", authorities.stream().filter(value -> !value.startsWith("ROLE_")).toList());
        return new TokenResponse(accessToken, "Bearer", expiresIn, scope, user, null);
    }
}
