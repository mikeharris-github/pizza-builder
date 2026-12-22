package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER: code behind POST /developers, where developers get their first key.
// WebConfig lets this one endpoint through without a key.
@RestController
public class DeveloperController {

    private final DeveloperService developerService;

    public DeveloperController(DeveloperService developerService) {
        this.developerService = developerService;
    }

    @PostMapping("/developers")
    public ResponseEntity<Developer> signUp(@RequestBody DeveloperRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(developerService.signUp(request));
    }
}
