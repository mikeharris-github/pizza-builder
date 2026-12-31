package com.mikeharris.pizzabuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

// Tests which keys work with which products. Set up the same way as OrderTest.
// Each test uses its own made-up email, so they can't affect each other.
@SpringBootTest(properties = {
        "pizza.api-keys=test-key",
        "spring.datasource.url=jdbc:h2:mem:test"
})
@AutoConfigureMockMvc
class ProductApprovalTest {

    @Autowired
    private MockMvc api;
    @Autowired
    private ProductionKeyService productionKeys;
    @Autowired
    private VerificationService verifications;
    @Autowired
    private VerificationStore results;
    @Autowired
    private ApiKeyStore apiKeys;

    @Test
    void anUnverifiedProductionKeyOnlyWorksWithTheStoreLocator() throws Exception {
        String key = productionKeys.create("unverified@example.com").apiKey();

        api.perform(get("/stores?zip=60614").header("x-api-key", key))
                .andExpect(status().isOk());

        // All of Pizza Builder is off limits, even the menu.
        api.perform(get("/sizes").header("x-api-key", key))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("product_not_approved"));
        api.perform(post("/quotes").header("x-api-key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"size\": \"large\", \"crust\": \"pan\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void approvalTakesEffectRightAway() throws Exception {
        String email = "verified@example.com";
        String key = productionKeys.create(email).apiKey();

        // Approved: the same key now opens Pizza Builder.
        results.save(email, new VerificationStore.Saved("approved", 1, "individual", List.of()));
        api.perform(get("/sizes").header("x-api-key", key)).andExpect(status().isOk());

        // Approval cleared: Pizza Builder closes again, and the Store Locator still works.
        verifications.startOver(email);
        api.perform(get("/sizes").header("x-api-key", key)).andExpect(status().isForbidden());
        api.perform(get("/stores?zip=60614").header("x-api-key", key)).andExpect(status().isOk());
    }

    @Test
    void sandboxKeysNeverNeedApproval() throws Exception {
        String key = KeyMaker.newKey(KeyMaker.SANDBOX_PREFIX);
        apiKeys.add(key, "sandbox@example.com", "sandbox");
        api.perform(get("/sizes").header("x-api-key", key)).andExpect(status().isOk());
        api.perform(get("/stores?zip=60614").header("x-api-key", key)).andExpect(status().isOk());
    }

    // A typo should say "no such endpoint", not "you're not approved".
    @Test
    void aMistypedAddressStillGetsNotFound() throws Exception {
        String key = productionKeys.create("typo@example.com").apiKey();
        api.perform(get("/stors").header("x-api-key", key))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("unknown_path"));
    }
}
