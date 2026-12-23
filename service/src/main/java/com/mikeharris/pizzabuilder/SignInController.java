package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: signing in to the developer portal.
// This is for a person using the website, so it doesn't need an API key.
@RestController
public class SignInController {

    private final SignInService signInService;

    public SignInController(SignInService signInService) {
        this.signInService = signInService;
    }

    // 202 Accepted means "we got your request", without saying whether the email has an account.
    @PostMapping("/sign-in-links")
    public ResponseEntity<SignInResponse> requestLink(@RequestBody SignInRequest request) {
        signInService.requestLink(request.email());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(new SignInResponse(
                "If that email has an account, a sign-in link is on its way."));
    }
}
