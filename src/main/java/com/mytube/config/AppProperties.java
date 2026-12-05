package com.mytube.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds the "app.*" section of application.yml. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Storage storage, Jwt jwt) {

    public record Storage(String location) {
    }

    public record Jwt(String secret, long expirationMs) {
    }
}
