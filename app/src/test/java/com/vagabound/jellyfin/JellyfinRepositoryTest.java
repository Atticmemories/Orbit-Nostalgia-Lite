package com.vagabound.jellyfin;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class JellyfinRepositoryTest {
    private MockWebServer server;
    private JellyfinRepository repo;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        repo = new JellyfinRepository(server.url("/").toString(), "tok123", "usr1");
    }

    @After
    public void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    public void testGetViews() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"Items\":[{\"Name\":\"Movies\",\"Id\":\"m1\"}]}").setResponseCode(200));
        List<JSONObject> views = repo.getViews();
        assertEquals(1, views.size());
        assertEquals("Movies", views.get(0).getString("Name"));
        assertEquals("m1", views.get(0).getString("Id"));
    }

    @Test
    public void testGetPlaybackInfo() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"MediaSources\":[{\"Id\":\"ms1\",\"SupportsDirectPlay\":true}]}").setResponseCode(200));
        JSONObject pi = repo.getPlaybackInfo("item1");
        assertNotNull(pi);
        assertTrue(pi.has("MediaSources"));
    }
}
