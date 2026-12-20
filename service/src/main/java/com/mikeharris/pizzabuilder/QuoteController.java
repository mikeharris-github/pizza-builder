package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

// CONTROLLER LAYER (the server taking the order): code behind POST /quotes and GET /quotes/{id}.
// It only handles the web part and hands the real work to QuoteService.
@RestController
public class QuoteController {

    private final QuoteService quoteService;

    public QuoteController(QuoteService quoteService) {
        this.quoteService = quoteService;
    }

    // POST /quotes -> prices a pizza and returns the quote with status 201 Created.
    // Nothing is ordered. @RequestBody turns the JSON the developer sent into a PizzaRequest.
    @PostMapping("/quotes")
    public ResponseEntity<Quote> createQuote(@RequestBody PizzaRequest request) {
        Quote quote = quoteService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(quote);
    }

    // GET /quotes/{id} -> returns a quote made earlier.
    // @PathVariable takes the {id} part of the URL, e.g. qt_8f3k2m.
    @GetMapping("/quotes/{id}")
    public Quote getQuote(@PathVariable String id) {
        return quoteService.findById(id);
    }
}
