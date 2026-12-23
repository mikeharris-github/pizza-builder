package com.mikeharris.pizzabuilder;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: signing in to the developer portal.
// This is for a person using the website, so it doesn't need an API key.
@RestController
public class SignInController {

    static final String SESSION_COOKIE = "pizza_session";

    private final SignInService signInService;
    private final Duration sessionTtl;
    private final boolean usesHttps;

    public SignInController(SignInService signInService,
                            @Value("${pizza.session-ttl}") Duration sessionTtl,
                            @Value("${pizza.portal-url}") String portalUrl) {
        this.signInService = signInService;
        this.sessionTtl = sessionTtl;
        this.usesHttps = portalUrl.startsWith("https://");
    }

    // 202 Accepted means "we got your request", without saying whether the email has an account.
    @PostMapping("/sign-in-links")
    public ResponseEntity<SignInResponse> requestLink(@RequestBody SignInRequest request) {
        signInService.requestLink(request.email());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(new SignInResponse(
                "If that email has an account, a sign-in link is on its way."));
    }

    // Opening the link from step 3. Either way, we send the browser on to the sign-in page,
    // which shows the result. That also takes the code out of the address bar.
    @GetMapping("/sign-in")
    public ResponseEntity<Void> openLink(@RequestParam(defaultValue = "") String code) {
        Optional<String> sessionId = signInService.openLink(code);
        if (sessionId.isEmpty()) {
            return goTo("/signin.html?result=link-failed").build();
        }
        return goTo("/signin.html?result=signed-in")
                .header(HttpHeaders.SET_COOKIE, sessionCookie(sessionId.get()).toString())
                .build();
    }

    // The cookie that tells us who you are on every later visit.
    private ResponseCookie sessionCookie(String sessionId) {
        return ResponseCookie.from(SESSION_COOKIE, sessionId)
                .httpOnly(true)      // code running on the page can't read it
                .sameSite("Lax")     // other websites can't use it to send changes as you
                .secure(usesHttps)   // only sent over https, once the portal has it
                .path("/")           // sent to every page on this site
                .maxAge(sessionTtl)  // the browser deletes it after this long
                .build();
    }

    // 303 See Other: "the answer is on this other page, go there".
    private ResponseEntity.BodyBuilder goTo(String page) {
        return ResponseEntity.status(HttpStatus.SEE_OTHER).location(URI.create(page));
    }
}
