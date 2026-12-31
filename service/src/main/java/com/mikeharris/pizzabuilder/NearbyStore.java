package com.mikeharris.pizzabuilder;

import java.util.List;

// One store in a search result. Matches the NearbyStore schema in store-locator.yaml.
public record NearbyStore(String id, String name, StoreData.Address address, List<String> orderTypes,
                          boolean openNow, double distanceMiles) {}
