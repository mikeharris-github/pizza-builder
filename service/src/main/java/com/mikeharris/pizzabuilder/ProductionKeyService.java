package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// SERVICE LAYER: makes production keys, but only for people who have been approved.
// The page hides the button from everyone else, but the rule has to live here:
// anyone can skip a page and call the endpoint directly.
@Service
public class ProductionKeyService {

    private final VerificationService verifications;
    private final ApiKeyStore apiKeys;

    public ProductionKeyService(VerificationService verifications, ApiKeyStore apiKeys) {
        this.verifications = verifications;
        this.apiKeys = apiKeys;
    }

    public Developer create(String email) {
        if (!verifications.current(email).status().equals("approved")) {
            // 403 Forbidden means "we know who you are, but you can't do this (yet)".
            throw new ApiException(HttpStatus.FORBIDDEN, new ApiError(
                    "not_verified", "You need to be verified before you can create a production key.", null,
                    "Complete verification at /production-key.html."));
        }
        String key = KeyMaker.newKey(KeyMaker.PRODUCTION_PREFIX);
        apiKeys.add(key, email, "production");
        return new Developer(email, key);
    }
}
