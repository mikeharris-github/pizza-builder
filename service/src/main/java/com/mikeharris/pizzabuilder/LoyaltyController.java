package com.mikeharris.pizzabuilder;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: code behind the Loyalty API, the portal's third product.
@RestController
public class LoyaltyController {

    // One made-up customer for now. An API key tells us which developer is calling, but not
    // which customer they're asking about. Customer sign-in (OAuth) will tell us that.
    private static final PointsBalance TEST_CUSTOMER = new PointsBalance(240);

    // GET /loyalty/points -> the customer's balance.
    // It doesn't accept a customer id on purpose. If it did, any developer could look up anyone.
    @GetMapping("/loyalty/points")
    public PointsBalance getPoints() {
        return TEST_CUSTOMER;
    }
}
