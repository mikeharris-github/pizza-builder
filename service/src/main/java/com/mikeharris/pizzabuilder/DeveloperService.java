package com.mikeharris.pizzabuilder;

import org.springframework.stereotype.Service;

// SERVICE LAYER: signs up a developer and makes their sandbox key.
// Signing up twice with the same email gives you a second key.
@Service
public class DeveloperService {

    private final ApiKeyStore apiKeys;

    public DeveloperService(ApiKeyStore apiKeys) {
        this.apiKeys = apiKeys;
    }

    public Developer signUp(DeveloperRequest request) {
        String email = EmailCheck.clean(request.email(), "We need an email to create your key.");
        String key = KeyMaker.newKey(KeyMaker.SANDBOX_PREFIX);
        apiKeys.add(key, email, "sandbox");
        return new Developer(email, key);
    }
}
