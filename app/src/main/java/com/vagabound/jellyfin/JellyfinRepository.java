package com.vagabound.jellyfin;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.*;

public final class JellyfinRepository {
    private final String baseUrl;
    private final String accessToken;
    private final String userId;

    public JellyfinRepository(String baseUrl, String accessToken, String userId) {
        this.baseUrl = JellyfinClient.normalize(baseUrl);
        this.accessToken = accessToken;
        this.userId = userId;
    }

    private HttpURLConnection get(String path) throws Exception {
        URL url = new URL(baseUrl + path);
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod("GET");
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        c.setRequestProperty("X-Emby-Token", accessToken);
        return c;
    }

    private HttpURLConnection post(String path, JSONObject json) throws Exception {
        URL url = new URL(baseUrl + path);
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        c.setRequestProperty("X-Emby-Token", accessToken);
        c.setRequestProperty("Content-Type", "application/json");
        c.setDoOutput(true);
        try (OutputStream os = c.getOutputStream()) {
            os.write(json.toString().getBytes("UTF-8"));
        }
        return c;
    }

    public List<JSONObject> getViews() throws Exception {
        HttpURLConnection c = get("/Users/" + userId + "/Views");
        if (c.getResponseCode() != 200) throw new IOException("Failed views HTTP " + c.getResponseCode());
        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();

        JSONObject json = new JSONObject(sb.toString());
        JSONArray items = json.optJSONArray("Items");
        List<JSONObject> list = new ArrayList<>();
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                list.add(items.getJSONObject(i));
            }
        }
        return list;
    }

    public List<JSONObject> getItems(String parentId, String includeTypes) throws Exception {
        String path = "/Items?Recursive=true";
        if (parentId != null && !parentId.isEmpty()) path += "&ParentId=" + URLEncoder.encode(parentId, "UTF-8");
        if (includeTypes != null && !includeTypes.isEmpty()) path += "&IncludeItemTypes=" + URLEncoder.encode(includeTypes, "UTF-8");
        path += "&Fields=MediaSources,Overview,Genres,People,ProductionYear";

        HttpURLConnection c = get(path);
        if (c.getResponseCode() != 200) throw new IOException("Failed items HTTP " + c.getResponseCode());
        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();

        JSONObject json = new JSONObject(sb.toString());
        JSONArray items = json.optJSONArray("Items");
        List<JSONObject> list = new ArrayList<>();
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                list.add(items.getJSONObject(i));
            }
        }
        return list;
    }

    public JSONObject getPlaybackInfo(String itemId) throws Exception {
        JSONObject profile = new JSONObject();
        try {
            profile.put("MaxStreamingBitrate", 120000000);
            profile.put("MaxStaticBitrate", 120000000);

            JSONArray directPlay = new JSONArray();
            JSONObject dp = new JSONObject();
            dp.put("Container", "mkv,mov,mp4,webm");
            dp.put("Type", "Video");
            dp.put("VideoCodec", "h264,hevc,vp9,av1");
            dp.put("AudioCodec", "aac,ac3,eac3,opus,flac,mp3");
            directPlay.put(dp);
            profile.put("DirectPlayProfiles", directPlay);

            JSONArray subProfiles = new JSONArray();
            String[] fmts = {"srt", "ass", "vtt", "pgssub", "dvdsub"};
            for (String f : fmts) {
                JSONObject sp = new JSONObject();
                sp.put("Format", f);
                sp.put("Method", "External");
                subProfiles.put(sp);
            }
            profile.put("SubtitleProfiles", subProfiles);
        } catch (org.json.JSONException e) {
            throw new IOException(e);
        }

        JSONObject req = new JSONObject();
        try {
            req.put("UserId", userId);
            req.put("DeviceProfile", profile);
            req.put("MaxStreamingBitrate", 120000000);
        } catch (org.json.JSONException e) {
            throw new IOException(e);
        }

        HttpURLConnection c = post("/Items/" + itemId + "/PlaybackInfo", req);
        if (c.getResponseCode() != 200) throw new IOException("Failed PlaybackInfo HTTP " + c.getResponseCode());
        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();

        return new JSONObject(sb.toString());
    }

    public String getImageUrl(String itemId, String tag) {
        if (tag == null || tag.isEmpty()) return null;
        return baseUrl + "/Items/" + itemId + "/Images/Primary?tag=" + tag + "&maxWidth=800";
    }

    public String getBackdropUrl(String itemId, String tag) {
        if (tag == null || tag.isEmpty()) return null;
        return baseUrl + "/Items/" + itemId + "/Images/Backdrop?tag=" + tag + "&maxWidth=1920";
    }
}
