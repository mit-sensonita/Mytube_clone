package com.mytube.security;

/**
 * The signed-in user, taken from the JWT. Inject it in controllers with
 * {@code @AuthenticationPrincipal AuthUser me} (it is null for anonymous visitors).
 */
public record AuthUser(Long id, String username) {
}
