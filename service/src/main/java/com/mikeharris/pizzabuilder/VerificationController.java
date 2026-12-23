package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: receives the production key form, and says where someone stands.
// Like the dashboard, it checks the session cookie, because this is for a person, not their code.
@RestController
public class VerificationController {

    private final SessionStore sessions;
    private final VerificationService verificationService;

    public VerificationController(SessionStore sessions, VerificationService verificationService) {
        this.sessions = sessions;
        this.verificationService = verificationService;
    }

    // The page calls this when it opens, so it can show a result instead of an empty form.
    @GetMapping("/verifications")
    public ResponseEntity<Verification> current(
            @CookieValue(name = SignInController.SESSION_COOKIE, defaultValue = "") String sessionId) {
        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(verificationService.current(signedInEmail(sessionId)));
    }

    @PostMapping("/verifications")
    public ResponseEntity<Verification> submit(
            @CookieValue(name = SignInController.SESSION_COOKIE, defaultValue = "") String sessionId,
            @RequestBody VerificationRequest request) {
        return ResponseEntity.status(HttpStatus.OK)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(verificationService.submit(signedInEmail(sessionId), request));
    }

    // Demo only: the "Start over" button. 204 No Content means "done, nothing to send back".
    @PostMapping("/verifications/start-over")
    public ResponseEntity<Void> startOver(
            @CookieValue(name = SignInController.SESSION_COOKIE, defaultValue = "") String sessionId) {
        verificationService.startOver(signedInEmail(sessionId));
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    // The email comes from the session, never from the form, so nobody can verify as someone else.
    private String signedInEmail(String sessionId) {
        return sessions.findEmail(sessionId).orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED, new ApiError(
                        "not_signed_in", "You're not signed in, or your session has ended.", null,
                        "Sign in again at /signin.html.")));
    }
}
