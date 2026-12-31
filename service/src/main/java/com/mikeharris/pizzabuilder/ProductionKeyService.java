package com.mikeharris.pizzabuilder;

import org.springframework.stereotype.Service;

// SERVICE LAYER: makes production keys. Any signed-in developer can have one.
// The key alone doesn't open every product: ApiKeyInterceptor checks that on each call.
@Service
public class ProductionKeyService {

    private final ApiKeyStore apiKeys;

    public ProductionKeyService(ApiKeyStore apiKeys) {
        this.apiKeys = apiKeys;
    }

    public Developer create(String email) {
        String key = KeyMaker.newKey(KeyMaker.PRODUCTION_PREFIX);
        apiKeys.add(key, email, "production");
        return new Developer(email, key);
    }
}
