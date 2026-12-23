package com.mikeharris.pizzabuilder;

import java.util.HashSet;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// The guest list: every API key the service accepts. Keys come from two places:
//   1. Settings: pizza.api-keys, read each time the service starts.
//   2. Sign-ups: keys from POST /developers, saved in the database so they survive a restart.
//      Only a hash of each key is saved, so a stolen database has no working keys in it.
@Component
public class ApiKeyStore {

    private final Set<String> settingsKeys = new HashSet<>();

    // Sends SQL to the database. Spring Boot sets it up from application.properties.
    private final JdbcClient database;

    public ApiKeyStore(@Value("${pizza.api-keys}") String keys, JdbcClient database) {
        this.database = database;
        for (String key : keys.split(",")) {
            if (!key.isBlank()) {
                settingsKeys.add(key.trim());
            }
        }
    }

    // Saves a new row with the key's hash. Each ? is filled in with a value from params, in order.
    // The database treats those values only as data, so nobody can sneak SQL in through the email box.
    public void add(String key, String email) {
        database.sql("INSERT INTO api_keys (key_hash, email) VALUES (?, ?)")
                .params(Hashing.hash(key), email)
                .update();
    }

    // Is this key on the list? Checks the settings first, then hashes the key and looks for that
    // hash in the database.
    public boolean isValid(String key) {
        if (key == null) {
            return false;
        }
        if (settingsKeys.contains(key)) {
            return true;
        }
        int matches = database.sql("SELECT COUNT(*) FROM api_keys WHERE key_hash = ?")
                .param(Hashing.hash(key))
                .query(Integer.class)
                .single();
        return matches > 0;
    }

    // Has anyone signed up with this email? LOWER makes Dev@Example.com match dev@example.com.
    public boolean hasSignedUp(String email) {
        int matches = database.sql("SELECT COUNT(*) FROM api_keys WHERE LOWER(email) = LOWER(?)")
                .param(email)
                .query(Integer.class)
                .single();
        return matches > 0;
    }
}
