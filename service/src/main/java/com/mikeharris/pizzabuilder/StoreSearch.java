package com.mikeharris.pizzabuilder;

import java.util.List;

// What GET /stores sends back. Matches the StoreSearch schema in store-locator.yaml.
public record StoreSearch(String searchedZip, List<NearbyStore> stores) {}
