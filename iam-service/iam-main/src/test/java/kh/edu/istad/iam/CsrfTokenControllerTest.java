package kh.edu.istad.iam;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import jakarta.servlet.http.Cookie;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.security.web.csrf.DefaultCsrfToken;

import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CsrfTokenControllerTest {

    @Test
    void csrfEndpointReturnsMaskedTokenAndNoStoreHeader() {
        var repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        var handler = new XorCsrfTokenRequestAttributeHandler();
        var request = new MockHttpServletRequest("GET", "/csrf");
        var response = new MockHttpServletResponse();

        handler.handle(request, response, repository.loadDeferredToken(request, response));
        var csrfToken = (org.springframework.security.web.csrf.CsrfToken)
                request.getAttribute(org.springframework.security.web.csrf.CsrfToken.class.getName());

        var result = new CsrfTokenController().csrf(csrfToken, response);
        assertEquals(200, result.getStatusCode().value());
        assertEquals("no-store", result.getHeaders().getCacheControl());

        Map<String, String> body = result.getBody();
        assertNotNull(body);
        assertEquals("_csrf", body.get("parameterName"));
        assertEquals("X-XSRF-TOKEN", body.get("headerName"));

        String maskedToken = body.get("token");
        assertNotNull(maskedToken);
        // XorCsrfTokenRequestAttributeHandler encodes randomBytes(36) + xor(rawUuidBytes(36)) = 72 bytes.
        assertEquals(72, Base64.getUrlDecoder().decode(maskedToken).length);

        assertNotNull(response.getCookie("XSRF-TOKEN"));
        var loaded = new DefaultCsrfToken(
                "X-XSRF-TOKEN", "_csrf", response.getCookie("XSRF-TOKEN").getValue());

        var verifyRequest = new MockHttpServletRequest("POST", "/login");
        verifyRequest.setCookies(new Cookie("XSRF-TOKEN", loaded.getToken()));
        verifyRequest.setParameter("_csrf", maskedToken);
        assertEquals(loaded.getToken(), handler.resolveCsrfTokenValue(verifyRequest, loaded));
    }

    @Test
    void validMaskedTokenIsAcceptedWhenCookieAndRequestUseSameToken() {
        var fixture = csrfFixture();
        assertEquals(fixture.rawToken(), fixture.handler().resolveCsrfTokenValue(
                fixture.postRequest(fixture.maskedToken()), fixture.rawCsrfToken()));
    }

    @Test
    void invalidMaskedTokenIsRejected() {
        var fixture = csrfFixture();
        assertNotEquals(fixture.rawToken(), fixture.handler().resolveCsrfTokenValue(
                fixture.postRequest(fixture.maskedToken() + "invalid"), fixture.rawCsrfToken()));
    }

    @Test
    void missingTokenIsRejected() {
        var fixture = csrfFixture();
        assertNull(fixture.handler().resolveCsrfTokenValue(
                fixture.postRequest(null), fixture.rawCsrfToken()));
    }

    private CsrfFixture csrfFixture() {
        var repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        var handler = new XorCsrfTokenRequestAttributeHandler();
        var getRequest = new MockHttpServletRequest("GET", "/csrf");
        var getResponse = new MockHttpServletResponse();
        handler.handle(getRequest, getResponse, repository.loadDeferredToken(getRequest, getResponse));
        var maskedToken = ((org.springframework.security.web.csrf.CsrfToken)
                getRequest.getAttribute(org.springframework.security.web.csrf.CsrfToken.class.getName())).getToken();
        var rawCsrfToken = new DefaultCsrfToken(
                "X-XSRF-TOKEN", "_csrf", getResponse.getCookie("XSRF-TOKEN").getValue());
        return new CsrfFixture(repository, handler, maskedToken, rawCsrfToken);
    }

    private record CsrfFixture(
            CookieCsrfTokenRepository repository,
            XorCsrfTokenRequestAttributeHandler handler,
            String maskedToken,
            org.springframework.security.web.csrf.CsrfToken rawCsrfToken) {
        String rawToken() { return rawCsrfToken.getToken(); }

        MockHttpServletRequest postRequest(String token) {
            var request = new MockHttpServletRequest("POST", "/login");
            request.setCookies(new Cookie("XSRF-TOKEN", rawToken()));
            if (token != null) request.setParameter("_csrf", token);
            return request;
        }
    }
}
