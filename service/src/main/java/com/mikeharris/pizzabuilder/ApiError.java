package com.mikeharris.pizzabuilder;

import com.fasterxml.jackson.annotation.JsonInclude;

// The one error shape every endpoint uses. Matches the Error schema in openapi.yaml.
// NON_NULL means "field" is left out of the JSON when there isn't one.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String code, String message, String field, String fix) {}
