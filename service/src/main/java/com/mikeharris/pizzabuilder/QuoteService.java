package com.mikeharris.pizzabuilder;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// SERVICE LAYER (the kitchen): the business logic for quoting a pizza.
// Checks the request against the rules, adds up the price, names the pizza and saves
// the quote. Nothing is ordered here: that happens later, from the quote's id.
@Service
public class QuoteService {

    static final int MAX_TOPPINGS = 3;

    private final MenuRepository menu;

    // Quotes, kept in memory for now. They disappear when the service stops.
    // GET /quotes/{id} reads from here.
    private final Map<String, Quote> quotes = new ConcurrentHashMap<>();

    // How long a quote stays valid. Set by pizza.quote-ttl in application.properties
    // (15 minutes). Shorten it there to test what happens when a quote expires.
    private final Duration quoteTtl;

    private final SecureRandom random = new SecureRandom();

    public QuoteService(MenuRepository menu, @Value("${pizza.quote-ttl:15m}") Duration quoteTtl) {
        this.menu = menu;
        this.quoteTtl = quoteTtl;
    }

    public Quote create(PizzaRequest request) {
        // Rule 1: size is required and must be on the menu.
        if (request.size() == null || request.size().isBlank()) {
            throw badRequest("missing_size", "A pizza needs a size.", "size",
                    "Add a size. Call GET /sizes to see the sizes you can choose.");
        }
        Size size = menu.findSize(request.size()).orElseThrow(() -> badRequest(
                "unknown_size", "We don't have a size called \"" + request.size() + "\".", "size",
                "Call GET /sizes to see the sizes you can choose."));

        // Rule 2: crust is required and must be on the menu.
        if (request.crust() == null || request.crust().isBlank()) {
            throw badRequest("missing_crust", "A pizza needs a crust.", "crust",
                    "Add a crust. Call GET /crusts to see the crusts you can choose.");
        }
        Crust crust = menu.findCrust(request.crust()).orElseThrow(() -> badRequest(
                "unknown_crust", "We don't have a crust called \"" + request.crust() + "\".", "crust",
                "Call GET /crusts to see the crusts you can choose."));

        // Rule 3: up to 3 toppings. No toppings at all means a plain cheese pizza.
        // A doubled topping (listed twice) counts as 2.
        List<String> toppingIds = request.toppings() == null ? List.of() : request.toppings();
        if (toppingIds.size() > MAX_TOPPINGS) {
            throw badRequest("too_many_toppings",
                    "A pizza can have up to " + MAX_TOPPINGS + " toppings. You sent " + toppingIds.size() + ".",
                    "toppings",
                    "Remove at least " + (toppingIds.size() - MAX_TOPPINGS)
                            + (toppingIds.size() - MAX_TOPPINGS == 1 ? " topping" : " toppings") + " and try again.");
        }

        // Rule 4: every topping must be on the menu.
        List<Topping> toppings = new ArrayList<>();
        for (String id : toppingIds) {
            Topping topping = menu.findTopping(id).orElseThrow(() -> badRequest(
                    "unknown_topping", "We don't have a topping called \"" + id + "\".", "toppings",
                    "Call GET /toppings to see the toppings you can choose."));
            toppings.add(topping);
        }

        // Price = size's base price + crust's extra price + each topping's price.
        BigDecimal price = size.basePrice().add(crust.extraPrice());
        for (Topping topping : toppings) {
            price = price.add(topping.price());
        }

        // The clock starts now. Seconds are enough, so we drop the fractions.
        Instant expiresAt = Instant.now().plus(quoteTtl).truncatedTo(ChronoUnit.SECONDS);

        Quote quote = new Quote(newId(), nameFor(crust, toppings), size.id(), crust.id(),
                List.copyOf(toppingIds), price, expiresAt);
        quotes.put(quote.id(), quote);
        return quote;
    }

    // Looks up a quote without throwing an error, so OrderService can decide
    // what to say when it's missing. Optional means "a quote, or nothing".
    public java.util.Optional<Quote> find(String id) {
        return java.util.Optional.ofNullable(quotes.get(id));
    }

    // Every quote past its expiry time, ordered or not. QuoteExpiryChecker uses this.
    public List<Quote> findExpired() {
        Instant now = Instant.now();
        return quotes.values().stream().filter(q -> now.isAfter(q.expiresAt())).toList();
    }

    // Looks up a quote made earlier. Unknown id -> 404 quote_not_found.
    public Quote findById(String id) {
        Quote quote = quotes.get(id);
        if (quote == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, new ApiError(
                    "quote_not_found", "We couldn't find a quote with id \"" + id + "\".", "id",
                    "Check the id returned by POST /quotes. Quotes are cleared when the service restarts."));
        }
        return quote;
    }

    // Gives each pizza a fun name, like "The Spicy Pan" or "The Garden Deep Dish".
    private String nameFor(Crust crust, List<Topping> toppings) {
        String style;
        if (toppings.isEmpty()) {
            style = "Classic Cheese";
        } else if (toppings.stream().anyMatch(t -> t.id().equals("jalapenos"))) {
            style = "Spicy";
        } else if (toppings.stream().distinct().count() < toppings.size()) {
            style = "Double";
        } else if (toppings.stream().allMatch(t -> t.category().equals("veggie"))) {
            style = "Garden";
        } else if (toppings.stream().filter(t -> t.category().equals("meat")).count() >= 2) {
            style = "Meat Lover's";
        } else {
            style = "House";
        }

        String crustWord = switch (crust.id()) {
            case "hand-tossed" -> "Hand-Tossed";
            case "deep-dish" -> "Deep Dish";
            default -> crust.name();
        };
        return "The " + style + " " + crustWord;
    }

    // Makes an id like "qt_8f3k2m".
    private String newId() {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder id = new StringBuilder("qt_");
        for (int i = 0; i < 6; i++) {
            id.append(chars.charAt(random.nextInt(chars.length())));
        }
        return id.toString();
    }

    private ApiException badRequest(String code, String message, String field, String fix) {
        return new ApiException(HttpStatus.BAD_REQUEST, new ApiError(code, message, field, fix));
    }
}
