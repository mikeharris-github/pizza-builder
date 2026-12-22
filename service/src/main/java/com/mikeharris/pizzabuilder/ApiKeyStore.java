package com.mikeharris.pizzabuilder;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// The guest list: every API key the service accepts, and who each one belongs to.
// Kept in memory for now, so keys from POST /developers disappear when the service stops.
@Component
public class ApiKeyStore {

    // key -> owner, e.g. "pb_test_..." -> "dev@example.com"
    private final Map<String, String> owners = new ConcurrentHashMap<>();

    // Starts with the keys from pizza.api-keys in application.properties
    // (or the PIZZA_API_KEYS environment variable, which overrides it).
    public ApiKeyStore(@Value("${pizza.api-keys}") String keys) {
        for (String key : keys.split(",")) {
            if (!key.isBlank()) {
                owners.put(key.trim(), "settings");
            }
        }
    }

    public void add(String key, String owner) {
        owners.put(key, owner);
    }

    public boolean isValid(String key) {
        return key != null && owners.containsKey(key);
    }
}
