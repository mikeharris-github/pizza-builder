package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: what a signed-in developer can see.
// It checks the session cookie, not an API key: this is for a person, not their code.
@RestController
public class DashboardController {

    private final SessionStore sessions;
    private final ApiKeyStore apiKeys;
    private final VerificationService verifications;

    public DashboardController(SessionStore sessions, ApiKeyStore apiKeys,
                               VerificationService verifications) {
        this.sessions = sessions;
        this.apiKeys = apiKeys;
        this.verifications = verifications;
    }

    // The browser sends the cookie by itself. The email comes from the session, never from the
    // request, so nobody can ask for someone else's keys.
    @GetMapping("/my-keys")
    public ResponseEntity<Dashboard> myKeys(
            @CookieValue(name = SignInController.SESSION_COOKIE, defaultValue = "") String sessionId) {
        String email = sessions.requireEmail(sessionId);
        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")  // don't keep a copy in the browser
                .body(new Dashboard(email, apiKeys.findByEmail(email), verifications.current(email)));
    }
}
