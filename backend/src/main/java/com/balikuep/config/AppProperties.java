package com.balikuep.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** The "app" section of application.yml. */
@ConfigurationProperties("app")
public record AppProperties(Jwt jwt, Admin admin, String cloudinaryUrl, Gemini gemini) {

    public record Jwt(String secret, Duration expiresIn) {
    }

    public record Admin(String email, String password) {
    }

    public record Gemini(String apiKey, String model) {
    }
}
