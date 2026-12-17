package com.mikeharris.pizzabuilder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// The starting point. Running this starts a small web server on port 8080
// and loads every controller in this package.
@SpringBootApplication
public class PizzaBuilderApplication {

    public static void main(String[] args) {
        SpringApplication.run(PizzaBuilderApplication.class, args);
    }
}
