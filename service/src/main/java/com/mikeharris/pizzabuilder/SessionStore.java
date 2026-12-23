package com.mikeharris.pizzabuilder;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Remembers who is signed in. Each row says "this session belongs to this email".
// The browser holds the session's ID in a cookie; the database holds only a hash of it.
@Component
public class SessionStore {

    private final JdbcClient database;

    public SessionStore(JdbcClient database) {
        this.database = database;
    }

    public void add(String sessionId, String email, Instant expiresAt) {
        // Tidy up first: sessions that have already expired are no use to anyone.
        database.sql("DELETE FROM sessions WHERE expires_at < ?")
                .param(forDatabase(Instant.now()))
                .update();
        database.sql("INSERT INTO sessions (session_hash, email, expires_at) VALUES (?, ?, ?)")
                .params(Hashing.hash(sessionId), email, forDatabase(expiresAt))
                .update();
    }

    // The same moment in time, in the form the database accepts.
    private OffsetDateTime forDatabase(Instant time) {
        return time.atOffset(ZoneOffset.UTC);
    }
}
