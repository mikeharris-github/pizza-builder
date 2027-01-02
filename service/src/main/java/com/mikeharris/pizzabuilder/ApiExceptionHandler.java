package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.servlet.http.HttpServletRequest;

// Catches errors from any controller and turns them into our ApiError JSON,
// so every endpoint sends errors in the same shape.
@RestControllerAdvice
public class ApiExceptionHandler {

    // The name of the note we leave on a request to say which error it got.
    // ApiKeyInterceptor reads it afterwards, to save failed orders.
    static final String ERROR_CODE = "pizza.errorCode";

    // Rule broken in the business logic (too many toppings, unknown topping...).
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleApiException(ApiException e, HttpServletRequest request) {
        request.setAttribute(ERROR_CODE, e.getError().code());
        return ResponseEntity.status(e.getStatus()).body(e.getError());
    }

    // The request body was missing or wasn't valid JSON.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleBadJson(HttpMessageNotReadableException e,
                                                  HttpServletRequest request) {
        request.setAttribute(ERROR_CODE, "invalid_json");
        String path = request.getRequestURI();
        // Show an example that fits the endpoint, so following our advice actually works.
        String example = switch (path) {
            case "/developers", "/sign-in-links" -> "{\"email\": \"dev@example.com\"}";
            case "/orders" -> "{\"quoteId\": \"qt_8f3k2m\"}";
            default -> "{\"size\": \"large\", \"crust\": \"pan\", \"toppings\": [\"pepperoni\"]}";
        };
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ApiError(
                "invalid_json",
                "We couldn't read the request body as JSON.",
                null,
                "Send a JSON body like " + example + "."));
    }

    // The URL doesn't match any endpoint, e.g. the old /pizzas. -> 404 unknown_path
    // Without this, Spring sends its own error, which has no code or fix.
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleUnknownPath(NoResourceFoundException e, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(
                "unknown_path",
                "This API has no endpoint at \"" + request.getRequestURI() + "\".",
                null,
                "Check the URL. The endpoints are /developers, /sizes, /crusts, /toppings, /quotes, /orders, /stores and /loyalty/points."));
    }

    // The URL is right but the method is wrong, e.g. GET /orders. -> 405 method_not_allowed
    // e.getHeaders() adds the standard Allow header, which lists the methods that work.
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleWrongMethod(HttpRequestMethodNotSupportedException e,
                                                      HttpServletRequest request) {
        String[] supported = e.getSupportedMethods();
        String methods = supported == null ? "a different method" : String.join(" or ", supported);
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).headers(e.getHeaders()).body(new ApiError(
                "method_not_allowed",
                request.getRequestURI() + " doesn't accept " + e.getMethod() + " requests.",
                null,
                "Use " + methods + " for this URL."));
    }
}
