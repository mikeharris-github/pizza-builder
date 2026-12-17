package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;

// Thrown by the business logic when a request breaks a rule.
// Carries the HTTP status (like 400) and the error to send back.
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final ApiError error;

    public ApiException(HttpStatus status, ApiError error) {
        super(error.message());
        this.status = status;
        this.error = error;
    }

    public HttpStatus getStatus() { return status; }
    public ApiError getError() { return error; }
}
