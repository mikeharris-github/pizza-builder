package com.mikeharris.pizzabuilder;

import java.util.List;

// The shape of stores.json. StoreRepository reads the file into these records.
// This is our own data, not what developers see: latitude and longitude stay out of the API.
public record StoreData(String timeZone, List<ZipCode> zipCodes, List<Store> stores) {

    // A zip code we support, and roughly where its center is.
    public record ZipCode(String zip, double latitude, double longitude) {}

    public record Store(String id, String name, Address address, double latitude, double longitude,
                        List<String> orderTypes, List<Hours> hours) {}

    // Matches the Address schema in store-locator.yaml.
    public record Address(String street, String city, String state, String zip) {}

    // One day's hours, like monday 11:00 to 22:00. Matches the Hours schema in store-locator.yaml.
    // A day that isn't in the list means the store is closed that day.
    public record Hours(String day, String opens, String closes) {}
}
