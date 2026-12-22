package com.mikeharris.pizzabuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

// Starts the whole service inside the test and sends it requests, the way curl does.
// It doesn't use port 8080, so it can run while the real service is running.
// The "mem" database lives only in memory, so tests never touch your saved keys.
@SpringBootTest(properties = {
        "pizza.api-keys=test-key",
        "spring.datasource.url=jdbc:h2:mem:test"
})
@AutoConfigureMockMvc
class OrderTest {

    @Autowired
    private MockMvc api;

    // The most important rule in the API: one quote can never become two orders.
    @Test
    void aQuoteCanOnlyBeOrderedOnce() throws Exception {
        // 1. Get a quote and keep its id.
        String quote = api.perform(post("/quotes")
                        .header("x-api-key", "test-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"size\": \"large\", \"crust\": \"pan\", \"toppings\": [\"pepperoni\", \"jalapenos\"]}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String quoteId = JsonPath.read(quote, "$.id");
        String order = "{\"quoteId\": \"" + quoteId + "\"}";

        // 2. The first order works.
        api.perform(post("/orders")
                        .header("x-api-key", "test-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(order))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("placed"));

        // 3. The same order again is refused, with our error code.
        api.perform(post("/orders")
                        .header("x-api-key", "test-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(order))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("quote_already_used"));
    }
}
