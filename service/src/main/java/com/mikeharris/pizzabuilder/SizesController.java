package com.mikeharris.pizzabuilder;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: code behind GET /sizes. The data now comes from MenuRepository.
@RestController
public class SizesController {

    private final MenuRepository menu;

    // Spring hands us the MenuRepository automatically ("dependency injection").
    public SizesController(MenuRepository menu) {
        this.menu = menu;
    }

    @GetMapping("/sizes")
    public List<Size> listSizes() {
        return menu.allSizes();
    }
}
