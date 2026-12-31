package com.mikeharris.pizzabuilder;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Repository;

import com.fasterxml.jackson.databind.ObjectMapper;

// REPOSITORY LAYER (the pantry): the one place that holds the store data.
// MenuRepository keeps its data in the code. This one reads a file, stores.json, once at startup,
// so you can change a store without touching any Java.
@Repository
public class StoreRepository {

    private final StoreData data;

    // ObjectMapper turns JSON into Java records. Spring gives us one that's already set up.
    // If the file is missing or broken, the service won't start, so we find out right away.
    public StoreRepository(ObjectMapper json) throws IOException {
        try (InputStream file = new ClassPathResource("stores.json").getInputStream()) {
            this.data = json.readValue(file, StoreData.class);
        }
    }

    public String timeZone() { return data.timeZone(); }
    public List<StoreData.Store> allStores() { return data.stores(); }

    // Optional means "might not be found".
    public Optional<StoreData.ZipCode> findZip(String zip) {
        return data.zipCodes().stream().filter(z -> z.zip().equals(zip)).findFirst();
    }

    public Optional<StoreData.Store> findStore(String id) {
        return data.stores().stream().filter(s -> s.id().equals(id)).findFirst();
    }
}
