package com.vagabound.jellyfin;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.*;

public class JellyfinClientAuthTest {
    private MockWebServer server;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    public void testAuthenticateSuccess() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"AccessToken\":\"tok123\",\"User\":{\"Id\":\"usr1\"}}").setResponseCode(200));
        String url = server.url("/").toString();
        JellyfinClient.AuthResult res = JellyfinClient.authenticate(url, "Ananta", "9874", "dev1");
        assertEquals("tok123", res.accessToken);
        assertEquals("usr1", res.userId);
    }

    @Test
    public void testProbeServerSuccess() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"ServerName\":\"Jellyfin\"}").setResponseCode(200));
        String url = server.url("/").toString();
        String active = JellyfinClient.probeServer(Arrays.asList("http://invalid-address:8096", url));
        assertNotNull(active);
        assertTrue(active.startsWith("http://"));
    }

    @Test
    public void testQuickConnectFlow() throws Exception {
        // Initiate response
        server.enqueue(new MockResponse().setBody("{\"Secret\":\"sec999\",\"Code\":\"1234\"}").setResponseCode(200));
        // Poll response
        server.enqueue(new MockResponse().setBody("{\"Authenticated\":true,\"AccessToken\":\"tokQC\",\"User\":{\"Id\":\"usrQC\"}}").setResponseCode(200));

        String url = server.url("/").toString();
        JellyfinClient.QuickConnectInit init = JellyfinClient.initQuickConnect(url);
        assertEquals("sec999", init.secret);
        assertEquals("1234", init.code);

        boolean authed = JellyfinClient.pollQuickConnect(url, init.secret);
        assertTrue(authed);
    }
}
