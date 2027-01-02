package com.mikeharris.pizzabuilder;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// Tells Spring to run ApiKeyInterceptor in front of everything except the portal's pages
// and the endpoints they use.
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ApiKeyInterceptor apiKeyInterceptor;

    public WebConfig(ApiKeyInterceptor apiKeyInterceptor) {
        this.apiKeyInterceptor = apiKeyInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(apiKeyInterceptor)
                .addPathPatterns("/**")      // every endpoint
                .excludePathPatterns(
                        "/error",        // Spring's built-in error page
                        "/",             // the home page
                        "/index.html",   // the home page's file, which Spring shows at "/"
                        "/menu.js",      // the menu every page shares
                        "/developers",   // sign-up: you don't have a key yet
                        "/signup.html",  // the sign-up page, for the same reason
                        "/pizza-builder.html", // the Pizza Builder product page
                        "/store-locator.html", // the Store Locator product page
                        "/loyalty.html", // the Loyalty product page
                        "/portal.css",   // the portal's design
                        "/explorer.html", // the API explorer: it sends your key with each request it makes
                        "/openapi.yaml", // the API spec, which the explorer reads
                        "/store-locator.yaml", // the Store Locator's spec
                        "/loyalty.yaml", // the Loyalty API's spec
                        "/quickstart.html", // the quickstart: you get your key there
                        "/sign-in-links", // sign-in: for people using the portal, not code using the API
                        "/sign-in",      // opening a sign-in link
                        "/signin.html",  // the sign-in page
                        "/sign-out",     // signing out
                        "/my-keys",      // the dashboard's data: checks the session cookie instead
                        "/dashboard.html", // the dashboard page (it holds no data itself)
                        "/production-key.html", // the production key form (it holds no data either)
                        "/verifications/**", // that form's data, and starting over: checks the session cookie too
                        "/production-keys", // creating a production key: checks the session cookie too
                        "/funnel",       // the funnel's totals (no emails)
                        "/funnel.html"); // the funnel page
    }
}
