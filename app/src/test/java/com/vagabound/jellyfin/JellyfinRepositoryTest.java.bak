package com.vagabound.jellyfin;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.json.JSONArray;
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
    public void testGetItems() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"Items\":[{\"Name\":\"Avatar\",\"Id\":\"item1\",\"Type\":\"Movie\"}]}").setResponseCode(200));
        List<JSONObject> items = repo.getItems("parent1", "Movie");
        assertEquals(1, items.size());
        assertEquals("Avatar", items.get(0).getString("Name"));
        assertEquals("Movie", items.get(0).getString("Type"));
    }

    @Test
    public void testGetPlaybackInfo() throws Exception {
        server.enqueue(new MockResponse().setBody("{\"MediaSources\":[{\"Id\":\"ms1\",\"SupportsDirectPlay\":true}]}").setResponseCode(200));
        JSONObject pi = repo.getPlaybackInfo("item1");
        assertNotNull(pi);
        assertTrue(pi.has("MediaSources"));

        RecordedRequest req = server.takeRequest();
        assertEquals("POST", req.getMethod());
        assertEquals("/Items/item1/PlaybackInfo", req.getPath());
        assertEquals("tok123", req.getHeader("X-Emby-Token"));

        String body = req.getBody().readUtf8();
        JSONObject jsonReq = new JSONObject(body);
        JSONObject profile = jsonReq.getJSONObject("DeviceProfile");
        assertNotNull(profile);

        boolean foundVideoCodec = false;
        JSONArray dpProfiles = profile.getJSONArray("DirectPlayProfiles");
        for (int i = 0; i < dpProfiles.length(); i++) {
            JSONObject dp = dpProfiles.getJSONObject(i);
            String vCodec = dp.optString("VideoCodec");
            if (vCodec.contains("h264") && vCodec.contains("hevc")) {
                foundVideoCodec = true;
            }
        }
        assertTrue("DeviceProfile should support H.264 and HEVC", foundVideoCodec);

        boolean foundAss = false;
        JSONArray subProfiles = profile.getJSONArray("SubtitleProfiles");
        for (int i = 0; i < subProfiles.length(); i++) {
            JSONObject sp = subProfiles.getJSONObject(i);
            if ("ass".equalsIgnoreCase(sp.optString("Format")) && "External".equalsIgnoreCase(sp.optString("Method"))) {
                foundAss = true;
            }
        }
        assertTrue("DeviceProfile should support external ASS subtitles", foundAss);
    }

    @Test
    public void testImageUrls() {
        String base = server.url("/").toString();
        if (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        assertEquals(base + "/Items/123/Images/Primary?tag=xyz&maxWidth=800", repo.getImageUrl("123", "xyz"));
        assertNull(repo.getImageUrl("123", null));
        assertEquals(base + "/Items/123/Images/Backdrop?tag=bg&maxWidth=1920", repo.getBackdropUrl("123", "bg"));
    }
}
