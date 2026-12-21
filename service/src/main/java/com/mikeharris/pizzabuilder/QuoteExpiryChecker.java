package com.mikeharris.pizzabuilder;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

// The kitchen timer. Once a minute, finds quotes that expired without being ordered
// and tells the developer's app by sending a quote.expired webhook.
// Not built yet: signing, retries, and developers registering their own URLs.
@Component
public class QuoteExpiryChecker {

    private static final Logger log = LoggerFactory.getLogger(QuoteExpiryChecker.class);

    private final QuoteService quoteService;
    private final OrderService orderService;
    private final ObjectMapper json;
    private final String webhookUrl;

    // Quotes we've already sent an event for, so each one is sent only once.
    private final Set<String> alreadySent = ConcurrentHashMap.newKeySet();

    // Sends the request. It does the job curl did when we sent the event by hand.
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public QuoteExpiryChecker(QuoteService quoteService, OrderService orderService, ObjectMapper json,
                              @Value("${pizza.webhook-url:}") String webhookUrl) {
        this.quoteService = quoteService;
        this.orderService = orderService;
        this.json = json;
        this.webhookUrl = webhookUrl.trim();
    }

    // Runs 60 seconds after the last check finished.
    @Scheduled(fixedDelay = 60_000)
    public void checkForExpiredQuotes() {
        // Rule 1: no URL, no sending.
        if (webhookUrl.isEmpty()) {
            return;
        }
        for (Quote quote : quoteService.findExpired()) {
            // Rule 2: skip quotes that were ordered.
            if (orderService.isOrdered(quote.id())) {
                continue;
            }
            // Rule 3: send each event once. add() returns false if the id was already there.
            if (alreadySent.add(quote.id())) {
                send(quote);
            }
        }
    }

    // Builds the event and POSTs it to the developer's URL. There are no retries yet,
    // so if this fails, the event is lost and we only write it to the log.
    private void send(Quote quote) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("quoteId", quote.id());
        data.put("name", quote.name());
        data.put("price", quote.price());
        data.put("expiresAt", quote.expiresAt());

        String eventId = "evt_" + UUID.randomUUID().toString().replace("-", "");
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("id", eventId);
        event.put("type", "quote.expired");
        event.put("created", Instant.now().truncatedTo(ChronoUnit.SECONDS));
        event.put("data", data);

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(webhookUrl))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(event)))
                    .build();
            int status = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();

            // Any 2xx status is the developer's app saying "got it".
            if (status >= 200 && status < 300) {
                log.info("Webhook {} sent for quote {}: got {}", eventId, quote.id(), status);
            } else {
                log.warn("Webhook {} for quote {} was not accepted: got {}", eventId, quote.id(), status);
            }
        } catch (InterruptedException e) {
            // The service is shutting down.
            Thread.currentThread().interrupt();
        } catch (IOException | IllegalArgumentException e) {
            // The URL couldn't be reached, or isn't a valid URL.
            log.warn("Webhook {} for quote {} couldn't be sent: {}", eventId, quote.id(), e.toString());
        }
    }
}
