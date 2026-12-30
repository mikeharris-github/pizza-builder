package com.mikeharris.pizzabuilder;

// Where developers' calls come from, for the funnel page.
// Someone who has used two sources counts in both, but only once in developers.
public record CallSources(int developers, int button, int ownCode, int aiAgent) {}
