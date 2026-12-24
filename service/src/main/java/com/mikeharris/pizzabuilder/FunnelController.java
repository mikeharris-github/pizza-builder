package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: the numbers behind the funnel page.
// Anyone can open it for now, so it only ever returns totals.
@RestController
public class FunnelController {

    private final FunnelService funnel;

    public FunnelController(FunnelService funnel) {
        this.funnel = funnel;
    }

    @GetMapping("/funnel")
    public ResponseEntity<Funnel> funnel() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")  // always show the latest numbers
                .body(funnel.current());
    }
}
