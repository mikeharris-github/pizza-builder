package com.mikeharris.pizzabuilder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

// Tests the Store Locator API. Set up the same way as OrderTest.
@SpringBootTest(properties = {
        "pizza.api-keys=test-key",
        "spring.datasource.url=jdbc:h2:mem:test"
})
@AutoConfigureMockMvc
class StoreTest {

    @Autowired
    private MockMvc api;

    // The main promise: a zip code with no store still gets the nearest ones, closest first.
    @Test
    void aZipWithNoStoreGetsTheNearestThree() throws Exception {
        api.perform(get("/stores?zip=60614").header("x-api-key", "test-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.searchedZip").value("60614"))
                .andExpect(jsonPath("$.stores.length()").value(3))
                .andExpect(jsonPath("$.stores[0].id").value("store_lakeview"))
                .andExpect(jsonPath("$.stores[0].distanceMiles").value(1.1))
                .andExpect(jsonPath("$.stores[1].id").value("store_wicker_park"))
                .andExpect(jsonPath("$.stores[2].id").value("store_north_center"));
    }

    // Wicker Park is closer to 60614 but only delivers, so the third spot goes to the next store.
    @Test
    void carryoutSkipsStoresThatOnlyDeliver() throws Exception {
        api.perform(get("/stores?zip=60614&orderType=carryout").header("x-api-key", "test-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stores.length()").value(3))
                .andExpect(jsonPath("$.stores[0].id").value("store_lakeview"))
                .andExpect(jsonPath("$.stores[1].id").value("store_north_center"))
                .andExpect(jsonPath("$.stores[2].id").value("store_loop"));
    }

    @Test
    void anUnknownOrderTypeIsAnError() throws Exception {
        api.perform(get("/stores?zip=60614&orderType=dinein").header("x-api-key", "test-key"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("unknown_order_type"))
                .andExpect(jsonPath("$.field").value("orderType"));
    }

    @Test
    void eachBadZipGetsItsOwnError() throws Exception {
        expectZipError("/stores", "missing_zip");
        expectZipError("/stores?zip=6061", "invalid_zip");
        expectZipError("/stores?zip=90210", "unsupported_zip");
    }

    @Test
    void aStoreCanBeLookedUpById() throws Exception {
        api.perform(get("/stores/store_lakeview").header("x-api-key", "test-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Lakeview"))
                .andExpect(jsonPath("$.hours.length()").value(7));
        api.perform(get("/stores/store_nowhere").header("x-api-key", "test-key"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("store_not_found"));
    }

    @Test
    void storesNeedAKeyToo() throws Exception {
        api.perform(get("/stores?zip=60614"))
                .andExpect(status().isUnauthorized());
    }

    // January 4, 2027 is a Monday. The made-up store opens at 11:00 and closes at 22:00, Mondays only.
    @Test
    void openNowFollowsTheHours() {
        List<StoreData.Hours> hours = List.of(new StoreData.Hours("monday", "11:00", "22:00"));
        assertFalse(StoreService.isOpen(hours, chicago(4, 10, 59)));
        assertTrue(StoreService.isOpen(hours, chicago(4, 11, 0)));
        assertTrue(StoreService.isOpen(hours, chicago(4, 21, 59)));
        assertFalse(StoreService.isOpen(hours, chicago(4, 22, 0)));
        assertFalse(StoreService.isOpen(hours, chicago(5, 12, 0))); // Tuesday isn't listed
    }

    private ZonedDateTime chicago(int day, int hour, int minute) {
        return ZonedDateTime.of(2027, 1, day, hour, minute, 0, 0, ZoneId.of("America/Chicago"));
    }

    private void expectZipError(String url, String code) throws Exception {
        api.perform(get(url).header("x-api-key", "test-key"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(code));
    }
}
