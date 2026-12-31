package com.mikeharris.pizzabuilder;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

// SERVICE LAYER (the kitchen): finds the nearest stores and works out which are open.
@Service
public class StoreService {

    private static final int STORES_TO_RETURN = 3;
    private static final List<String> ORDER_TYPES = List.of("delivery", "carryout");
    private static final double EARTH_RADIUS_MILES = 3958.8;

    private final StoreRepository stores;

    public StoreService(StoreRepository stores) {
        this.stores = stores;
    }

    // The nearest stores to a zip code, closest first. They don't have to be in that zip code.
    // orderType is optional: null means the developer didn't send one, so every store counts.
    public StoreSearch findNearest(String zip, String orderType) {
        StoreData.ZipCode from = checkZip(zip);
        checkOrderType(orderType);
        ZonedDateTime now = now();
        // Filter first, so the 3 we keep are all stores the customer can use.
        // Then sort by the exact distance and keep the first 3. Rounding comes last,
        // so two stores that round to the same number still end up in the right order.
        List<NearbyStore> nearest = stores.allStores().stream()
                .filter(store -> orderType == null || store.orderTypes().contains(orderType))
                .sorted(Comparator.comparingDouble(store -> milesBetween(from, store)))
                .limit(STORES_TO_RETURN)
                .map(store -> new NearbyStore(store.id(), store.name(), store.address(), store.orderTypes(),
                        isOpen(store.hours(), now), roundToTenth(milesBetween(from, store))))
                .toList();
        return new StoreSearch(from.zip(), nearest);
    }

    public StoreDetails findById(String id) {
        StoreData.Store store = stores.findStore(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                new ApiError("store_not_found",
                        "We couldn't find a store with id \"" + id + "\".",
                        "id",
                        "Search for stores to get an id, like GET /stores?zip=60614.")));
        return new StoreDetails(store.id(), store.name(), store.address(), store.orderTypes(),
                isOpen(store.hours(), now()), stores.timeZone(), store.hours());
    }

    // Three different problems, so three different messages.
    private StoreData.ZipCode checkZip(String zip) {
        if (zip == null || zip.isBlank()) {
            throw badZip("missing_zip", "We need a zip code to find stores.",
                    "Add a zip code, like GET /stores?zip=60614.");
        }
        // [0-9]{5} means exactly five digits.
        if (!zip.matches("[0-9]{5}")) {
            throw badZip("invalid_zip", "\"" + zip + "\" isn't a 5-digit zip code.",
                    "Send exactly 5 digits, like 60614.");
        }
        return stores.findZip(zip).orElseThrow(() -> badZip("unsupported_zip",
                "This demo doesn't cover zip code " + zip + ".",
                "Try a Chicago-area zip code, like 60614. The docs for GET /stores list them all."));
    }

    // An error, not a guess: if we ignored a typo, the developer would get every store
    // and think the filter had worked.
    private void checkOrderType(String orderType) {
        if (orderType != null && !ORDER_TYPES.contains(orderType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, new ApiError("unknown_order_type",
                    "We don't have an order type called \"" + orderType + "\".",
                    "orderType",
                    "Send delivery or carryout, or leave orderType out to see every store."));
        }
    }

    private ApiException badZip(String code, String message, String fix) {
        return new ApiException(HttpStatus.BAD_REQUEST, new ApiError(code, message, "zip", fix));
    }

    // The time where the stores are, not where this computer is.
    private ZonedDateTime now() {
        return ZonedDateTime.now(ZoneId.of(stores.timeZone()));
    }

    // Is a store with these hours open at this moment? Open at 11:00 exactly, closed at 22:00 exactly.
    // Takes the time as an input, so a test can pick any day and hour.
    // It doesn't handle closing after midnight. No store in stores.json does.
    static boolean isOpen(List<StoreData.Hours> hours, ZonedDateTime when) {
        LocalTime time = when.toLocalTime();
        return hours.stream()
                .filter(day -> day.day().equalsIgnoreCase(when.getDayOfWeek().name()))
                .anyMatch(day -> !time.isBefore(LocalTime.parse(day.opens()))
                        && time.isBefore(LocalTime.parse(day.closes())));
    }

    // Straight-line distance between two points on a globe (the "haversine" formula).
    // You don't need to follow the math: two locations go in, and miles come out.
    private static double milesBetween(StoreData.ZipCode from, StoreData.Store to) {
        double fromLat = Math.toRadians(from.latitude());
        double toLat = Math.toRadians(to.latitude());
        double latChange = toLat - fromLat;
        double lonChange = Math.toRadians(to.longitude() - from.longitude());
        double a = Math.pow(Math.sin(latChange / 2), 2)
                + Math.cos(fromLat) * Math.cos(toLat) * Math.pow(Math.sin(lonChange / 2), 2);
        return 2 * EARTH_RADIUS_MILES * Math.asin(Math.sqrt(a));
    }

    private static double roundToTenth(double miles) {
        return Math.round(miles * 10) / 10.0;
    }
}
