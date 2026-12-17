package com.mikeharris.pizzabuilder;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// SERVICE LAYER (the kitchen): the business logic for building a pizza.
// Checks the order against the rules, adds up the price, names the pizza and saves it.
@Service
public class PizzaService {

    static final int MAX_TOPPINGS = 3;

    private final MenuRepository menu;

    // Built pizzas, kept in memory for now. They disappear when the service stops.
    // GET /pizzas/{id} will read from here.
    private final Map<String, Pizza> pizzas = new ConcurrentHashMap<>();

    private final SecureRandom random = new SecureRandom();

    public PizzaService(MenuRepository menu) {
        this.menu = menu;
    }

    public Pizza build(PizzaRequest request) {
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

        Pizza pizza = new Pizza(newId(), nameFor(crust, toppings), size.id(), crust.id(),
                List.copyOf(toppingIds), price);
        pizzas.put(pizza.id(), pizza);
        return pizza;
    }

    // Looks up a pizza built earlier. Unknown id -> 404 pizza_not_found.
    public Pizza findById(String id) {
        Pizza pizza = pizzas.get(id);
        if (pizza == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, new ApiError(
                    "pizza_not_found", "We couldn't find a pizza with id \"" + id + "\".", "id",
                    "Check the id returned by POST /pizzas. Pizzas are cleared when the service restarts."));
        }
        return pizza;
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

    // Makes an id like "pz_8f3k2m".
    private String newId() {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder id = new StringBuilder("pz_");
        for (int i = 0; i < 6; i++) {
            id.append(chars.charAt(random.nextInt(chars.length())));
        }
        return id.toString();
    }

    private ApiException badRequest(String code, String message, String field, String fix) {
        return new ApiException(HttpStatus.BAD_REQUEST, new ApiError(code, message, field, fix));
    }
}
