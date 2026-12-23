package com.mikeharris.pizzabuilder;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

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

    // The same moment in time, in the form the database accepts.
    private OffsetDateTime forDatabase(Instant time) {
        return time.atOffset(ZoneOffset.UTC);
    }
}
