package com.mikeharris.pizzabuilder;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import org.springframework.http.HttpStatus;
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

    // Whose session is this? Gives back nothing if it's unknown or has expired.
    public Optional<String> findEmail(String sessionId) {
        return database.sql("SELECT email FROM sessions WHERE session_hash = ? AND expires_at > ?")
                .params(Hashing.hash(sessionId), forDatabase(Instant.now()))
                .query(String.class)
                .optional();
    }

    // The same question for pages that need you signed in: no session stops the request with a 401.
    public String requireEmail(String sessionId) {
        return findEmail(sessionId).orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED, new ApiError(
                        "not_signed_in", "You're not signed in, or your session has ended.", null,
                        "Sign in again at /signin.html.")));
    }

    // Ends a session. After this, every copy of its cookie is useless.
    public void delete(String sessionId) {
        database.sql("DELETE FROM sessions WHERE session_hash = ?")
                .param(Hashing.hash(sessionId))
                .update();
    }

    // The same moment in time, in the form the database accepts.
    private OffsetDateTime forDatabase(Instant time) {
        return time.atOffset(ZoneOffset.UTC);
    }
}
