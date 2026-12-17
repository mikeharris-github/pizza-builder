package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Catches errors from any controller and turns them into our ApiError JSON,
// so every endpoint sends errors in the same shape.
@RestControllerAdvice
public class ApiExceptionHandler {

    // Rule broken in the business logic (too many toppings, unknown topping...).
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleApiException(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(e.getError());
    }

    // The request body was missing or wasn't valid JSON.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleBadJson(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                "invalid_json",
                "We couldn't read the request body as JSON.",
                null,
                "Send a JSON body like {\"size\": \"large\", \"crust\": \"pan\", \"toppings\": [\"pepperoni\"]}."));
    }
}
