package com.mikeharris.pizzabuilder;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Remembers each person's result and how many times they've tried. One row per email.
// It never sees the form's answers, so it can't save a Social Security number by accident.
@Component
public class VerificationStore {

    // What we saved about someone: their latest result, tries used so far,
    // whether they're verifying a person or a business, and which numbers need fixing.
    public record Saved(String status, int tries, String accountType, List<String> needs) {}

    private final JdbcClient database;

    public VerificationStore(JdbcClient database) {
        this.database = database;
    }

    public Optional<Saved> find(String email) {
        return database.sql("SELECT status, tries, account_type, needs FROM verifications WHERE email = ?")
                .param(sameCase(email))
                .query((row, number) -> new Saved(
                        row.getString("status"), row.getInt("tries"),
                        row.getString("account_type"), toList(row.getString("needs"))))
                .optional();
    }

    // MERGE means: update this person's row, or add one if they don't have one yet.
    public void save(String email, Saved result) {
        database.sql("MERGE INTO verifications (email, status, tries, account_type, needs) KEY (email) "
                        + "VALUES (?, ?, ?, ?, ?)")
                .params(sameCase(email), result.status(), result.tries(), result.accountType(),
                        String.join(",", result.needs()))
                .update();
    }

    // Forgets someone's result, as if they had never tried.
    public void delete(String email) {
        database.sql("DELETE FROM verifications WHERE email = ?")
                .param(sameCase(email))
                .update();
    }

    // The database holds the list as text, like "taxId,idNumber".
    private List<String> toList(String needs) {
        return needs.isEmpty() ? List.of() : List.of(needs.split(","));
    }

    // Dev@Example.com and dev@example.com are the same person.
    private String sameCase(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
