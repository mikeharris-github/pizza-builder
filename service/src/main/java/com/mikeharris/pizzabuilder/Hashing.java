package com.mikeharris.pizzabuilder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

// Scrambles secrets before they're saved. API keys and sign-in codes both use it.
final class Hashing {

    private Hashing() {}

    // Scrambles text with SHA-256. The same text always gives the same 64 characters,
    // but there's no way to turn those characters back into the text.
    static String hash(String secret) {
        try {
            byte[] scrambled = MessageDigest.getInstance("SHA-256")
                    .digest(secret.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(scrambled);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java version includes SHA-256", e);
        }
    }
}
