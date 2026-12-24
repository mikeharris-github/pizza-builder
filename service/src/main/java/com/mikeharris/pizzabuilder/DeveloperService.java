package com.mikeharris.pizzabuilder;

import org.springframework.stereotype.Service;

// SERVICE LAYER: signs up a developer and makes their sandbox key.
// Signing up twice with the same email gives you a second key.
@Service
public class DeveloperService {

    private final ApiKeyStore apiKeys;
    private final EventStore events;

    public DeveloperService(ApiKeyStore apiKeys, EventStore events) {
        this.apiKeys = apiKeys;
        this.events = events;
    }

    public Developer signUp(DeveloperRequest request) {
        String email = EmailCheck.clean(request.email(), "We need an email to create your key.");
        String key = KeyMaker.newKey(KeyMaker.SANDBOX_PREFIX);
        boolean isNew = !apiKeys.hasSignedUp(email);
        apiKeys.add(key, email, "sandbox");
        // Funnel step 1. A second key for the same person isn't a second sign-up.
        if (isNew) {
            events.saveOnce(email, EventStore.SIGNED_UP);
        }
        return new Developer(email, key);
    }
}
