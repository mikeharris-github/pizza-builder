package com.mikeharris.pizzabuilder;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Saves one-time sign-in codes in the database. Like API keys, only a hash of each one is saved.
@Component
public class SignInCodeStore {

    private final JdbcClient database;

    public SignInCodeStore(JdbcClient database) {
        this.database = database;
    }

    public void add(String code, String email, Instant expiresAt) {
        // Tidy up first: codes that have already expired are no use to anyone.
        database.sql("DELETE FROM sign_in_codes WHERE expires_at < ?")
                .param(forDatabase(Instant.now()))
                .update();
        database.sql("INSERT INTO sign_in_codes (code_hash, email, expires_at) VALUES (?, ?, ?)")
                .params(Hashing.hash(code), email, forDatabase(expiresAt))
                .update();
    }

    // Uses up a code. Gives back the email it was made for, or nothing if the code is
    // unknown, expired or already used.
    public Optional<String> use(String code) {
        String codeHash = Hashing.hash(code);
        Optional<String> email = database.sql("SELECT email FROM sign_in_codes WHERE code_hash = ? AND expires_at > ?")
                .params(codeHash, forDatabase(Instant.now()))
                .query(String.class)
                .optional();

        // Delete it so it can't be used again. The database says how many rows it deleted, so if
        // the same link is opened twice at the same moment, only one of them gets a 1 and signs in.
        int deleted = database.sql("DELETE FROM sign_in_codes WHERE code_hash = ?")
                .param(codeHash)
                .update();
        return deleted == 1 ? email : Optional.empty();
    }

    // The same moment in time, in the form the database accepts.
    private OffsetDateTime forDatabase(Instant time) {
        return time.atOffset(ZoneOffset.UTC);
    }
}
