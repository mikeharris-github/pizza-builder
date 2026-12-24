package com.mikeharris.pizzabuilder;

import java.util.Locale;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Saves the steps developers reach, so we can count them as a funnel.
// Each step is saved once per developer, not once per key.
@Component
public class EventStore {

    static final String SIGNED_UP = "signed_up";
    static final String FIRST_CALL = "first_call";

    private final JdbcClient database;

    public EventStore(JdbcClient database) {
        this.database = database;
    }

    // Saves this step, unless the developer already has it.
    public void saveOnce(String email, String name) {
        if (has(email, name)) {
            return;
        }
        database.sql("INSERT INTO events (email, name) VALUES (?, ?)")
                .params(sameCase(email), name)
                .update();
    }

    // Has this developer reached this step before?
    public boolean has(String email, String name) {
        int matches = database.sql("SELECT COUNT(*) FROM events WHERE email = ? AND name = ?")
                .params(sameCase(email), name)
                .query(Integer.class)
                .single();
        return matches > 0;
    }

    // Dev@Example.com and dev@example.com are the same person.
    private String sameCase(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
