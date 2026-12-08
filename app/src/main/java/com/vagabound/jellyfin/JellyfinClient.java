package com.vagabound.jellyfin;

/**
 * Entry point for the Vagabound Jellyfin API client.
 *
 * <p>Scaffolding only. Authentication, failover and Quick Connect are added by the
 * Jellyfin client task; this class exists so the build graph and test wiring are proven
 * end to end.
 */
public final class JellyfinClient {

    private JellyfinClient() {
    }

    /**
     * Normalizes a user-entered server base URL: trims surrounding whitespace and
     * removes trailing slashes so paths can be appended with a single {@code /}.
     */
    public static String normalize(String baseUrl) {
        if (baseUrl == null) {
            throw new IllegalArgumentException("baseUrl must not be null");
        }
        String trimmed = baseUrl.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
