package com.vagabound.jellyfin;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import java.util.Arrays;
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
    public void testBaseUrlNormalization() {
        assertEquals("http://192.168.1.15:8096", JellyfinClient.normalize("http://192.168.1.15:8096/"));
        assertEquals("http://192.168.1.15:8096", JellyfinClient.normalize("http://192.168.1.15:8096///"));
    }

    @Test
    public void testAuthenticateSuccess() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"AccessToken\":\"tok123\",\"ServerId\":\"srv99\",\"User\":{\"Id\":\"usr1\"}}").setResponseCode(200));
        String url = server.url("/").toString();
        JellyfinClient.AuthResult res = JellyfinClient.authenticate(url, "Ananta", "9874", "dev1");
        assertEquals("tok123", res.accessToken);
        assertEquals("srv99", res.serverId);
        assertEquals("usr1", res.userId);
    }

    @Test
    public void testProbeServer() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200));
        String url = server.url("/").toString();
        String found = JellyfinClient.probeServer(Arrays.asList("http://bad-ip:8096", url));
        assertEquals(JellyfinClient.normalize(url), found);
    }

    @Test
    public void testQuickConnectInit() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"Authenticated\":false,\"Secret\":\"sec123\",\"Code\":\"482910\"}").setResponseCode(200));
        String url = server.url("/").toString();
        JellyfinClient.QuickConnectResult qc = JellyfinClient.initQuickConnect(url, "dev1");
        assertFalse(qc.authenticated);
        assertEquals("sec123", qc.secret);
        assertEquals("482910", qc.code);
    }

    @Test
    public void testQuickConnectPollAndExchange() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"Authenticated\":true,\"Secret\":\"sec123\",\"Code\":\"482910\"}").setResponseCode(200));
        server.enqueue(new MockResponse().setBody("{\"AccessToken\":\"tokQC\",\"ServerId\":\"srv99\",\"User\":{\"Id\":\"usr1\"}}").setResponseCode(200));
        String url = server.url("/").toString();
        JellyfinClient.QuickConnectResult poll = JellyfinClient.pollQuickConnect(url, "sec123");
        assertTrue(poll.authenticated);
        JellyfinClient.AuthResult auth = JellyfinClient.authenticateWithQuickConnect(url, "sec123", "dev1");
        assertEquals("tokQC", auth.accessToken);
    }
}
