package com.mikeharris.pizzabuilder;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

// Saves the steps developers reach, so we can count them as a funnel.
// Each step is saved once per developer, not once per key.
@Component
public class EventStore {

    static final String SIGNED_UP = "signed_up";
    static final String FIRST_CALL = "first_call";
    static final String FIRST_QUOTE = "first_quote";
    static final String FIRST_ORDER = "first_order";

    // Where a call came from.
    static final String BUTTON = "button";
    static final String AI_AGENT = "ai_agent";
    static final String OWN_CODE = "own_code";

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

    // Saves the first call from this source, unless the developer already has one.
    public void saveSourceOnce(String email, String source) {
        int matches = database.sql("SELECT COUNT(*) FROM call_sources WHERE email = ? AND source = ?")
                .params(sameCase(email), source)
                .query(Integer.class)
                .single();
        if (matches > 0) {
            return;
        }
        database.sql("INSERT INTO call_sources (email, source) VALUES (?, ?)")
                .params(sameCase(email), source)
                .update();
    }

    // How many developers have called from this source? The table holds one row per developer per source.
    public int countSource(String source) {
        return database.sql("SELECT COUNT(*) FROM call_sources WHERE source = ?")
                .param(source)
                .query(Integer.class)
                .single();
    }

    // How many developers have called from any source? DISTINCT counts each person once.
    public int countAllSources() {
        return database.sql("SELECT COUNT(DISTINCT email) FROM call_sources")
                .query(Integer.class)
                .single();
    }

    // Saves a failed order. Unlike the steps above, every attempt gets its own row.
    public void saveOrderError(String email, int status, String code) {
        database.sql("INSERT INTO order_errors (email, status, code) VALUES (?, ?, ?)")
                .params(sameCase(email), status, code)
                .update();
    }

    // Failed orders added up by error, most common first.
    // COUNT(*) counts every attempt. COUNT(DISTINCT email) counts each developer once.
    public List<OrderErrorCount> countOrderErrors() {
        return database.sql("SELECT code, status, COUNT(*) AS attempts, COUNT(DISTINCT email) AS developers "
                        + "FROM order_errors GROUP BY code, status ORDER BY attempts DESC, code")
                .query((row, number) -> new OrderErrorCount(
                        row.getString("code"),
                        row.getInt("status"),
                        row.getInt("attempts"),
                        row.getInt("developers")))
                .list();
    }

    // Has this developer reached this step before?
    public boolean has(String email, String name) {
        int matches = database.sql("SELECT COUNT(*) FROM events WHERE email = ? AND name = ?")
                .params(sameCase(email), name)
                .query(Integer.class)
                .single();
        return matches > 0;
    }

    // How many developers have reached this step? DISTINCT counts each person once.
    public int count(String name) {
        return database.sql("SELECT COUNT(DISTINCT email) FROM events WHERE name = ?")
                .param(name)
                .query(Integer.class)
                .single();
    }

    // How long each developer took to get from one step to another, in seconds.
    // JOIN lines up a developer's two rows, so anyone missing the second step is left out.
    public List<Double> secondsBetween(String from, String to) {
        return database.sql("SELECT a.happened_at AS started, b.happened_at AS finished "
                        + "FROM events a JOIN events b ON a.email = b.email "
                        + "WHERE a.name = ? AND b.name = ?")
                .params(from, to)
                .query((row, number) -> Duration.between(
                        row.getObject("started", LocalDateTime.class),
                        row.getObject("finished", LocalDateTime.class)).toMillis() / 1000.0)
                .list();
    }

    // Dev@Example.com and dev@example.com are the same person.
    private String sameCase(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
