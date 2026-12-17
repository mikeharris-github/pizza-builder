package com.mikeharris.pizzabuilder;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: code behind GET /toppings. Same pattern as SizesController.
@RestController
public class ToppingsController {

    private final MenuRepository menu;

    public ToppingsController(MenuRepository menu) {
        this.menu = menu;
    }

    @GetMapping("/toppings")
    public List<Topping> listToppings() {
        return menu.allToppings();
    }
}
