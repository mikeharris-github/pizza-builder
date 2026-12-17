package com.mikeharris.pizzabuilder;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: code behind GET /crusts. Same pattern as SizesController.
@RestController
public class CrustsController {

    private final MenuRepository menu;

    public CrustsController(MenuRepository menu) {
        this.menu = menu;
    }

    @GetMapping("/crusts")
    public List<Crust> listCrusts() {
        return menu.allCrusts();
    }
}
