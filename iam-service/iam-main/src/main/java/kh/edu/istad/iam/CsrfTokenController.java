package kh.edu.istad.iam;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Exposes the active CSRF request token for SPA forms using Spring Security's
 * configured XorCsrfTokenRequestAttributeHandler (BREACH-masked token) while
 * ensuring the backing CookieCsrfTokenRepository XSRF-TOKEN cookie is initialized.
 */
@RestController
public class CsrfTokenController {

    @GetMapping(value = "/csrf", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> csrf(CsrfToken csrfToken, HttpServletResponse response) {
        String token = csrfToken.getToken();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(Map.of(
                        "token", token,
                        "parameterName", csrfToken.getParameterName(),
                        "headerName", csrfToken.getHeaderName()
                ));
    }
}
