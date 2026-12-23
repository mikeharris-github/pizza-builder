package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: the "Create my production key" button.
@RestController
public class ProductionKeyController {

    private final SessionStore sessions;
    private final ProductionKeyService productionKeys;

    public ProductionKeyController(SessionStore sessions, ProductionKeyService productionKeys) {
        this.sessions = sessions;
        this.productionKeys = productionKeys;
    }

    // The only time the full key is ever sent. no-store tells the browser not to keep a copy.
    @PostMapping("/production-keys")
    public ResponseEntity<Developer> create(
            @CookieValue(name = SignInController.SESSION_COOKIE, defaultValue = "") String sessionId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(productionKeys.create(sessions.requireEmail(sessionId)));
    }
}
