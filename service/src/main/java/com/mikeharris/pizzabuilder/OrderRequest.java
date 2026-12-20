package com.mikeharris.pizzabuilder;

// What a developer sends to POST /orders. Matches the OrderRequest schema in openapi.yaml.
// Just the quote's id: the price and pizza come from the quote, not from the caller.
public record OrderRequest(String quoteId) {}
