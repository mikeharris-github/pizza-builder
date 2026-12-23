package com.mikeharris.pizzabuilder;

import java.security.SecureRandom;
import java.util.Base64;

// Makes new API keys. The start of a key tells you which kind it is, so nobody mixes them up.
final class KeyMaker {

    static final String SANDBOX_PREFIX = "pb_test_";
    static final String PRODUCTION_PREFIX = "pb_prod_";

    private static final SecureRandom RANDOM = new SecureRandom();

    private KeyMaker() {}

    // 24 random bytes written as text: far too many possibilities to guess.
    static String newKey(String prefix) {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return prefix + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
