package com.mikeharris.pizzabuilder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

// The starting point. Running this starts a small web server on port 8080
// and loads every controller in this package.
// @EnableScheduling turns on jobs that run on a timer, like QuoteExpiryChecker.
@SpringBootApplication
@EnableScheduling
public class PizzaBuilderApplication {

    public static void main(String[] args) {
        SpringApplication.run(PizzaBuilderApplication.class, args);
    }
}
