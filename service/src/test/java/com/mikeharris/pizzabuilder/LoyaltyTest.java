package com.mikeharris.pizzabuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

// Tests the Loyalty API. Set up the same way as OrderTest.
@SpringBootTest(properties = {
        "pizza.api-keys=test-key",
        "spring.datasource.url=jdbc:h2:mem:test"
})
@AutoConfigureMockMvc
class LoyaltyTest {

    @Autowired
    private MockMvc api;
    @Autowired
    private ProductionKeyService productionKeys;
    @Autowired
    private VerificationStore results;

    // STRICT means the response has to match exactly. If someone adds a name or email later,
    // this test fails.
    @Test
    void returnsThePointsAndNothingElse() throws Exception {
        api.perform(get("/loyalty/points").header("x-api-key", "test-key"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"points\": 240}", JsonCompareMode.STRICT));
    }

    @Test
    void aMissingOrWrongKeyIsRefused() throws Exception {
        api.perform(get("/loyalty/points"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("invalid_api_key"));
        api.perform(get("/loyalty/points").header("x-api-key", "wrong-key"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("invalid_api_key"));
    }

    // The product page and the spec are for people who don't have a key yet.
    @Test
    void thePageAndSpecOpenWithoutAKey() throws Exception {
        api.perform(get("/loyalty.html")).andExpect(status().isOk());
        api.perform(get("/loyalty.yaml")).andExpect(status().isOk());
    }

    // Customer data, so a production key is refused until its owner is verified.
    @Test
    void aProductionKeyNeedsVerification() throws Exception {
        String email = "loyalty@example.com";
        String key = productionKeys.create(email).apiKey();
        api.perform(get("/loyalty/points").header("x-api-key", key))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("product_not_approved"))
                .andExpect(jsonPath("$.message").value("Your production key isn't approved for the Loyalty API yet."));

        results.save(email, new VerificationStore.Saved("approved", 1, "individual", List.of()));
        api.perform(get("/loyalty/points").header("x-api-key", key)).andExpect(status().isOk());
    }
}
