package com.mikeharris.pizzabuilder;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// SERVICE LAYER: makes one-time sign-in links, so nobody needs a password.
// Not built yet: opening the link, which signs you in.
@Service
public class SignInService {

    private static final Logger log = LoggerFactory.getLogger(SignInService.class);

    private final ApiKeyStore apiKeys;
    private final SignInCodeStore codes;
    private final String portalUrl;
    private final Duration linkTtl;
    private final SecureRandom random = new SecureRandom();

    public SignInService(ApiKeyStore apiKeys, SignInCodeStore codes,
                         @Value("${pizza.portal-url}") String portalUrl,
                         @Value("${pizza.sign-in-link-ttl}") Duration linkTtl) {
        this.apiKeys = apiKeys;
        this.codes = codes;
        this.portalUrl = portalUrl;
        this.linkTtl = linkTtl;
    }

    public void requestLink(String typedEmail) {
        String email = EmailCheck.clean(typedEmail, "We need an email to send your sign-in link.");

        // No sign-up, no link. The page shows the same message either way, so a stranger
        // can't use it to find out who has an account. Only this log knows the difference.
        if (!apiKeys.hasSignedUp(email)) {
            log.info("No sign-in link made: {} hasn't signed up", email);
            return;
        }

        // Save the code's hash, and put the real code in the link.
        String code = newCode();
        codes.add(code, email, Instant.now().plus(linkTtl));

        // DEMO ONLY: a real service would email this link and never write it to a log,
        // because anyone who has the link can sign in.
        log.info("Sign-in link for {} (works for {} minutes): {}/sign-in?code={}",
                email, linkTtl.toMinutes(), portalUrl, code);
    }

    // 32 random bytes written as text: far too many possibilities to guess.
    private String newCode() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
