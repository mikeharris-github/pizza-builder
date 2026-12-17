package com.mikeharris.pizzabuilder;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Checks the API key on every request, BEFORE any controller runs.
// Think of it as the host at the restaurant door: no valid key, no table.
@Component
public class ApiKeyInterceptor implements HandlerInterceptor {

    static final String HEADER = "x-api-key";

    private final Set<String> validKeys;

    // @Value reads pizza.api-keys from application.properties
    // (or the PIZZA_API_KEYS environment variable, which overrides it).
    public ApiKeyInterceptor(@Value("${pizza.api-keys}") String keys) {
        this.validKeys = Arrays.stream(keys.split(","))
                .map(String::trim)
                .filter(k -> !k.isEmpty())
                .collect(Collectors.toSet());
    }

    // Runs before the controller. Returning true lets the request through;
    // throwing ApiException stops it and sends back a 401 error.
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String key = request.getHeader(HEADER);
        if (key == null || !validKeys.contains(key)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, new ApiError(
                    "invalid_api_key",
                    "We couldn't find a valid API key on this request.",
                    null,
                    "Send your key in the x-api-key header."));
        }
        return true;
    }
}
