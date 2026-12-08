package com.vagabound.jellyfin;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class JellyfinClientTest {
    @Test
    public void testBaseUrlNormalization() {
        assertEquals("http://192.168.1.15:8096", JellyfinClient.normalize("http://192.168.1.15:8096/"));
    }
}
