package com.mikeharris.pizzabuilder;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// SERVICE LAYER: the business logic for placing an order. This is the only place
// money is committed, so the hard rules live here, not in the MCP server or the app.
@Service
public class OrderService {

    private final QuoteService quoteService;

    // Placed orders, kept in memory for now, by order id.
    private final Map<String, Order> orders = new ConcurrentHashMap<>();

    // Which quotes have been ordered: quote id -> order id. This is what makes a
    // quote single-use.
    private final Map<String, String> usedQuotes = new ConcurrentHashMap<>();

    private final SecureRandom random = new SecureRandom();

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneOffset.UTC);

    public OrderService(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    public Order place(OrderRequest request) {
        String quoteId = request.quoteId();

        // Rule 1: a quote id is required. -> 400 missing_quote_id
        if (quoteId == null || quoteId.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, new ApiError(
                    "missing_quote_id", "Send the id of the quote you want to order.", "quoteId",
                    "Get a quote with POST /quotes, then send its id as quoteId."));
        }

        // Rule 2: the quote must exist. -> 404 quote_not_found
        Quote quote = quoteService.find(quoteId).orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND, new ApiError(
                        "quote_not_found", "We couldn't find a quote with id \"" + quoteId + "\".", "quoteId",
                        "Check the id returned by POST /quotes. Quotes are cleared when the service restarts.")));

        // Rule 3: the quote can't already be ordered. -> 409 quote_already_used
        // Checked before expiry: if it was ordered, that's the more useful thing to say.
        String existingOrderId = usedQuotes.get(quoteId);
        if (existingOrderId != null) {
            throw alreadyUsed(quoteId, existingOrderId);
        }

        // Rule 4: the quote can't be expired. -> 409 quote_expired
        if (Instant.now().isAfter(quote.expiresAt())) {
            throw new ApiException(HttpStatus.CONFLICT, new ApiError(
                    "quote_expired",
                    "Quote \"" + quoteId + "\" expired at " + TIME.format(quote.expiresAt()) + " UTC.",
                    "quoteId",
                    "Get a new quote with POST /quotes. Prices may have changed."));
        }

        // Claim the quote. putIfAbsent does "check and save" as one step, so if two
        // requests race to order the same quote, only one wins and the other gets
        // quote_already_used. That's the single-use rule holding even under pressure.
        String orderId = newId();
        String winner = usedQuotes.putIfAbsent(quoteId, orderId);
        if (winner != null) {
            throw alreadyUsed(quoteId, winner);
        }

        // The price comes from the quote, never from the caller.
        Order order = new Order(orderId, quote.id(), quote.name(), quote.price(), "placed",
                Instant.now().truncatedTo(ChronoUnit.SECONDS));
        orders.put(order.id(), order);
        return order;
    }

    // Was this quote ordered? QuoteExpiryChecker asks, so it can skip those quotes.
    public boolean isOrdered(String quoteId) {
        return usedQuotes.containsKey(quoteId);
    }

    // Looks up an order placed earlier. Unknown id -> 404 order_not_found.
    public Order findById(String id) {
        Order order = orders.get(id);
        if (order == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, new ApiError(
                    "order_not_found", "We couldn't find an order with id \"" + id + "\".", "id",
                    "Check the id returned by POST /orders. Orders are cleared when the service restarts."));
        }
        return order;
    }

    private ApiException alreadyUsed(String quoteId, String orderId) {
        return new ApiException(HttpStatus.CONFLICT, new ApiError(
                "quote_already_used",
                "Quote \"" + quoteId + "\" was already ordered as " + orderId + ".",
                "quoteId",
                "Look up the order with GET /orders/" + orderId + " instead of ordering again, or get a new quote."));
    }

    // Makes an id like "ord_4h7p1x".
    private String newId() {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder id = new StringBuilder("ord_");
        for (int i = 0; i < 6; i++) {
            id.append(chars.charAt(random.nextInt(chars.length())));
        }
        return id.toString();
    }
}
