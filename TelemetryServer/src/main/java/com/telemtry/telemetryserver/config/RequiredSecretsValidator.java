package com.telemtry.telemetryserver.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;

import java.util.Base64;

/**
 * Validates required secrets before the application context starts.
 *
 * Runs ahead of bean creation, so a missing or malformed JWT_SECRET is reported
 * clearly even when the database is unreachable, instead of surfacing later as
 * an obscure login failure.
 */
public class RequiredSecretsValidator implements EnvironmentPostProcessor, Ordered {

    private static final String JWT_SECRET = "security.jwt.key";
    private static final int MIN_KEY_BYTES = 32;

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {

        String key = environment.getProperty(JWT_SECRET);

        if (key == null || key.isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET is not set. Generate one with 'openssl rand -base64 48' "
                            + "and expose it as the JWT_SECRET environment variable.");
        }

        byte[] decoded;

        try {
            decoded = Base64.getDecoder().decode(key.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(
                    "JWT_SECRET must be Base64-encoded. Generate one with 'openssl rand -base64 48'.", e);
        }

        if (decoded.length < MIN_KEY_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET decodes to " + decoded.length + " bytes; at least " + MIN_KEY_BYTES
                            + " are required. Generate one with 'openssl rand -base64 48'.");
        }
    }

    @Override
    public int getOrder() {
        // After config data is loaded, before anything else acts on it.
        return Ordered.LOWEST_PRECEDENCE;
    }
}
