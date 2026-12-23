package com.mikeharris.pizzabuilder;

import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.stereotype.Service;

// SERVICE LAYER: signs up a developer and makes their sandbox key.
// Signing up twice with the same email gives you a second key.
@Service
public class DeveloperService {

    static final String SANDBOX_PREFIX = "pb_test_";

    private final ApiKeyStore apiKeys;
    private final SecureRandom random = new SecureRandom();

    public DeveloperService(ApiKeyStore apiKeys) {
        this.apiKeys = apiKeys;
    }

    public Developer signUp(DeveloperRequest request) {
        String email = EmailCheck.clean(request.email(), "We need an email to create your key.");
        String key = newSandboxKey();
        apiKeys.add(key, email);
        return new Developer(email, key);
    }

    // 24 random bytes written as text: far too many possibilities to guess.
    private String newSandboxKey() {
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        return SANDBOX_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
