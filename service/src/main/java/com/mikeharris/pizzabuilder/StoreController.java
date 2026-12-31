package com.mikeharris.pizzabuilder;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: code behind the Store Locator API, the portal's second product.
// It only handles the web part and hands the real work to StoreService.
@RestController
public class StoreController {

    private final StoreService storeService;

    public StoreController(StoreService storeService) {
        this.storeService = storeService;
    }

    // GET /stores?zip=60614 -> the 3 nearest stores.
    // GET /stores?zip=60614&orderType=carryout -> the 3 nearest stores that offer carryout.
    // @RequestParam takes each value after the "?". required = false lets a missing zip through,
    // so StoreService can send our own error instead of Spring's. orderType really is optional.
    @GetMapping("/stores")
    public StoreSearch findStores(@RequestParam(name = "zip", required = false) String zip,
                                  @RequestParam(name = "orderType", required = false) String orderType) {
        return storeService.findNearest(zip, orderType);
    }

    // GET /stores/{id} -> one store, with its weekly hours.
    @GetMapping("/stores/{id}")
    public StoreDetails getStore(@PathVariable String id) {
        return storeService.findById(id);
    }
}
