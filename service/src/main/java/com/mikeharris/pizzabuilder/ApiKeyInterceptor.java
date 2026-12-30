package com.mikeharris.pizzabuilder;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

// Checks the API key BEFORE any controller runs, on every endpoint except the ones WebConfig leaves out.
// Think of it as the host at the restaurant door: no valid key, no table.
@Component
public class ApiKeyInterceptor implements HandlerInterceptor {

    static final String HEADER = "x-api-key";

    // An optional label saying where the call came from. Anyone can send it or leave it off,
    // so it's for learning how people onboard, never for security.
    static final String SOURCE_HEADER = "x-call-source";

    private final ApiKeyStore apiKeys;
    private final EventStore events;

    public ApiKeyInterceptor(ApiKeyStore apiKeys, EventStore events) {
        this.apiKeys = apiKeys;
        this.events = events;
    }

    // Runs before the controller. Returning true lets the request through;
    // throwing ApiException stops it and sends back a 401 error.
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String key = request.getHeader(HEADER);
        // Two different problems, so two different messages: no key at all, or a key we don't know.
        if (key != null && !key.isBlank() && !apiKeys.isValid(key)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, new ApiError(
                    "invalid_api_key",
                    "We got an API key, but it isn't one we recognize.",
                    null,
                    "Check that you copied the whole key, with no spaces or extra text. Lost it? Get a new one from POST /developers."));
        }
        if (!apiKeys.isValid(key)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, new ApiError(
                    "invalid_api_key",
                    "We couldn't find a valid API key on this request.",
                    null,
                    "Send your key in the x-api-key header. No key yet? Get one from POST /developers."));
        }
        return true;
    }

    // Runs after the controller has finished, so we know whether the call worked.
    // Funnel step 2: only a successful call (a 200-type status) counts as a first call.
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            Exception problem) {
        boolean worked = problem == null && response.getStatus() >= 200 && response.getStatus() < 300;
        if (!worked) {
            saveFailedOrder(request, response, problem);
            return;
        }
        apiKeys.findEmail(request.getHeader(HEADER)).ifPresent(email -> {
            // Skip anyone who signed up before we tracked sign-ups: we don't know when they really started.
            if (events.has(email, EventStore.SIGNED_UP)) {
                events.saveOnce(email, EventStore.FIRST_CALL);
                events.saveSourceOnce(email, sourceOf(request));
                // Funnel step 3: they created a quote. Looking one up (GET) doesn't count.
                if (request.getMethod().equals("POST") && request.getRequestURI().equals("/quotes")) {
                    events.saveOnce(email, EventStore.FIRST_QUOTE);
                }
                // Funnel step 4: they placed an order. Failed attempts never get this far.
                if (request.getMethod().equals("POST") && request.getRequestURI().equals("/orders")) {
                    events.saveOnce(email, EventStore.FIRST_ORDER);
                }
            }
        });
    }

    // Only the two labels we know count. No label, or one we don't recognize, means the developer's own code.
    private String sourceOf(HttpServletRequest request) {
        String label = request.getHeader(SOURCE_HEADER);
        if (EventStore.BUTTON.equals(label) || EventStore.AI_AGENT.equals(label)) {
            return label;
        }
        return EventStore.OWN_CODE;
    }

    // Saves every failed order, not just the first, so we can see where developers get stuck.
    private void saveFailedOrder(HttpServletRequest request, HttpServletResponse response, Exception problem) {
        if (!request.getMethod().equals("POST") || !request.getRequestURI().equals("/orders")) {
            return;
        }
        // The note ApiExceptionHandler left. Empty (null) means it isn't one of our own errors.
        String code = (String) request.getAttribute(ApiExceptionHandler.ERROR_CODE);
        // If our code crashed, the 500 status hasn't been set yet, so fill it in.
        int status = problem != null ? 500 : response.getStatus();
        apiKeys.findEmail(request.getHeader(HEADER)).ifPresent(email -> {
            // The same rule as the funnel: only developers whose sign-up we tracked.
            if (events.has(email, EventStore.SIGNED_UP)) {
                events.saveOrderError(email, status, code);
            }
        });
    }
}
