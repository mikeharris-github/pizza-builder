package com.mikeharris.pizzabuilder;

import java.util.Locale;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Remembers each person's result and how many times they've tried. One row per email.
// It never sees the form's answers, so it can't save a Social Security number by accident.
@Component
public class VerificationStore {

    // What we saved about someone: their latest result, and tries used so far.
    public record Saved(String status, int tries) {}

    private final JdbcClient database;

    public VerificationStore(JdbcClient database) {
        this.database = database;
    }

    public Optional<Saved> find(String email) {
        return database.sql("SELECT status, tries FROM verifications WHERE email = ?")
                .param(sameCase(email))
                .query((row, number) -> new Saved(row.getString("status"), row.getInt("tries")))
                .optional();
    }

    // MERGE means: update this person's row, or add one if they don't have one yet.
    public void save(String email, String status, int tries) {
        database.sql("MERGE INTO verifications (email, status, tries) KEY (email) VALUES (?, ?, ?)")
                .params(sameCase(email), status, tries)
                .update();
    }

    // Forgets someone's result, as if they had never tried.
    public void delete(String email) {
        database.sql("DELETE FROM verifications WHERE email = ?")
                .param(sameCase(email))
                .update();
    }

    // Dev@Example.com and dev@example.com are the same person.
    private String sameCase(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
