package com.mikeharris.pizzabuilder;

import java.util.List;

// What GET /stores/{id} sends back. Matches the StoreDetails schema in store-locator.yaml.
public record StoreDetails(String id, String name, StoreData.Address address, List<String> orderTypes,
                           boolean openNow, String timeZone, List<StoreData.Hours> hours) {}
