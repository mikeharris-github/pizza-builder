package com.mikeharris.pizzabuilder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

// REPOSITORY LAYER (the pantry): the one place that holds the menu data.
// Controllers and the pizza service both read from here, so the data lives in one spot.
// Later this can read from a data file or database instead, without changing anything else.
@Repository
public class MenuRepository {

    private final List<Size> sizes = List.of(
            new Size("small", "Small", 10, new BigDecimal("9.00")),
            new Size("medium", "Medium", 12, new BigDecimal("11.00")),
            new Size("large", "Large", 14, new BigDecimal("13.00")));

    private final List<Crust> crusts = List.of(
            new Crust("thin", "Thin", new BigDecimal("0.00")),
            new Crust("hand-tossed", "Hand-tossed", new BigDecimal("0.00")),
            new Crust("pan", "Pan", new BigDecimal("1.00")),
            new Crust("stuffed", "Stuffed", new BigDecimal("2.50")),
            new Crust("deep-dish", "Chicago deep dish", new BigDecimal("3.00")));

    private final List<Topping> toppings = List.of(
            new Topping("pepperoni", "Pepperoni", "meat", new BigDecimal("1.50")),
            new Topping("sausage", "Sausage", "meat", new BigDecimal("1.50")),
            new Topping("mushrooms", "Mushrooms", "veggie", new BigDecimal("1.00")),
            new Topping("jalapenos", "Jalapeños", "veggie", new BigDecimal("1.00")),
            new Topping("onions", "Onions", "veggie", new BigDecimal("1.00")));

    public List<Size> allSizes() { return sizes; }
    public List<Crust> allCrusts() { return crusts; }
    public List<Topping> allToppings() { return toppings; }

    // Look one item up by its id. Optional means "might not be found".
    public Optional<Size> findSize(String id) {
        return sizes.stream().filter(s -> s.id().equals(id)).findFirst();
    }

    public Optional<Crust> findCrust(String id) {
        return crusts.stream().filter(c -> c.id().equals(id)).findFirst();
    }

    public Optional<Topping> findTopping(String id) {
        return toppings.stream().filter(t -> t.id().equals(id)).findFirst();
    }
}
