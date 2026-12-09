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

    public String getBaseUrl() { return baseUrl; }

    private HttpURLConnection request(String method, String path, JSONObject jsonBody) throws Exception {
        URL url = new URL(baseUrl + path);
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(6000);
        c.setReadTimeout(12000);
        c.setRequestProperty("X-Emby-Token", accessToken);
        if (jsonBody != null) {
            c.setRequestProperty("Content-Type", "application/json");
            c.setDoOutput(true);
            try (OutputStream os = c.getOutputStream()) {
                os.write(jsonBody.toString().getBytes("UTF-8"));
            }
        }
        return c;
    }

    private String readResponse(HttpURLConnection c) throws Exception {
        int code = c.getResponseCode();
        if (code < 200 || code >= 300) throw new IOException("Jellyfin HTTP " + code);
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            return sb.toString();
        }
    }

    private List<JSONObject> parseItemsArray(String raw) throws Exception {
        List<JSONObject> list = new ArrayList<>();
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return list;
        JSONArray items = trimmed.startsWith("[")
                ? new JSONArray(trimmed)
                : new JSONObject(trimmed).optJSONArray("Items");
        if (items != null) {
            for (int i = 0; i < items.length(); i++) {
                list.add(items.getJSONObject(i));
            }
        }
        return list;
    }

    public List<JSONObject> getViews() throws Exception {
        return parseItemsArray(readResponse(request("GET", "/Users/" + userId + "/Views", null)));
    }

    public List<JSONObject> getItems(String parentId, String includeTypes) throws Exception {
        String path = "/Users/" + URLEncoder.encode(userId, "UTF-8") + "/Items?Recursive=true";
        if (parentId != null && !parentId.isEmpty()) path += "&ParentId=" + URLEncoder.encode(parentId, "UTF-8");
        if (includeTypes != null && !includeTypes.isEmpty()) path += "&IncludeItemTypes=" + URLEncoder.encode(includeTypes, "UTF-8");
        path += "&SortBy=SortName&SortOrder=Ascending&Fields=MediaSources,Overview,Genres,People,ProductionYear,UserData,CommunityRating,OfficialRating,RunTimeTicks";
        return parseItemsArray(readResponse(request("GET", path, null)));
    }

    public List<JSONObject> getResumeItems(int limit) throws Exception {
        String path = "/Users/" + URLEncoder.encode(userId, "UTF-8")
                + "/Items/Resume?Limit=" + limit
                + "&Recursive=true&MediaTypes=Video"
                + "&Fields=MediaSources,Overview,Genres,ProductionYear,UserData,SeriesName,ParentIndexNumber,IndexNumber,RunTimeTicks";
        return parseItemsArray(readResponse(request("GET", path, null)));
    }

    public List<JSONObject> getLatestItems(String includeTypes, int limit) throws Exception {
        String path = "/Users/" + URLEncoder.encode(userId, "UTF-8")
                + "/Items/Latest?Limit=" + limit
                + "&IncludeItemTypes=" + URLEncoder.encode(includeTypes, "UTF-8")
                + "&Fields=MediaSources,Overview,Genres,ProductionYear,UserData,CommunityRating,OfficialRating,RunTimeTicks";
        return parseItemsArray(readResponse(request("GET", path, null)));
    }

    public List<JSONObject> getFavoriteItems() throws Exception {
        String path = "/Users/" + URLEncoder.encode(userId, "UTF-8")
                + "/Items?Recursive=true&Filters=IsFavorite&IncludeItemTypes=Movie,Series"
                + "&Fields=MediaSources,Overview,Genres,ProductionYear,UserData,CommunityRating,OfficialRating,RunTimeTicks";
        return parseItemsArray(readResponse(request("GET", path, null)));
    }

    public List<JSONObject> searchItems(String searchTerm) throws Exception {
        String path = "/Users/" + URLEncoder.encode(userId, "UTF-8")
                + "/Items?Recursive=true&IncludeItemTypes=Movie,Series"
                + "&SearchTerm=" + URLEncoder.encode(searchTerm, "UTF-8")
                + "&Limit=24&Fields=MediaSources,Overview,Genres,ProductionYear,UserData,CommunityRating,OfficialRating,RunTimeTicks";
        return parseItemsArray(readResponse(request("GET", path, null)));
    }

    public JSONObject getItemDetail(String itemId) throws Exception {
        String path = "/Users/" + URLEncoder.encode(userId, "UTF-8")
                + "/Items/" + URLEncoder.encode(itemId, "UTF-8");
        return new JSONObject(readResponse(request("GET", path, null)));
    }

    public List<JSONObject> getSeasons(String seriesId) throws Exception {
        String path = "/Shows/" + URLEncoder.encode(seriesId, "UTF-8")
                + "/Seasons?UserId=" + URLEncoder.encode(userId, "UTF-8");
        return parseItemsArray(readResponse(request("GET", path, null)));
    }

    public List<JSONObject> getEpisodes(String seriesId, String seasonId) throws Exception {
        String path = "/Shows/" + URLEncoder.encode(seriesId, "UTF-8")
                + "/Episodes?UserId=" + URLEncoder.encode(userId, "UTF-8")
                + "&SeasonId=" + URLEncoder.encode(seasonId, "UTF-8")
                + "&Fields=Overview,UserData,MediaSources,RunTimeTicks";
        return parseItemsArray(readResponse(request("GET", path, null)));
    }

    public boolean setFavorite(String itemId, boolean favorite) throws Exception {
        String path = "/Users/" + URLEncoder.encode(userId, "UTF-8")
                + "/FavoriteItems/" + URLEncoder.encode(itemId, "UTF-8");
        HttpURLConnection c = request(favorite ? "POST" : "DELETE", path, null);
        int code = c.getResponseCode();
        return code >= 200 && code < 300;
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

        return new JSONObject(readResponse(request("POST", "/Items/" + itemId + "/PlaybackInfo", req)));
    }

    public String getDirectStreamUrl(String itemId) {
        return baseUrl + "/Videos/" + itemId + "/stream?Static=true&api_key=" + accessToken;
    }

    public String getImageUrl(String itemId, String tag) {
        if (tag == null || tag.isEmpty()) return null;
        return baseUrl + "/Items/" + itemId + "/Images/Primary?tag=" + tag + "&maxWidth=480&quality=85";
    }

    public String getBackdropUrl(String itemId, String tag) {
        if (tag == null || tag.isEmpty()) return null;
        return baseUrl + "/Items/" + itemId + "/Images/Backdrop?tag=" + tag + "&maxWidth=1280&quality=85";
    }

    public String getThumbUrl(String itemId, String tag) {
        if (tag == null || tag.isEmpty()) return null;
        return baseUrl + "/Items/" + itemId + "/Images/Thumb?tag=" + tag + "&maxWidth=640&quality=85";
    }
}
