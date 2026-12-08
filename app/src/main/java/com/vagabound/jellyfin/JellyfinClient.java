package com.vagabound.jellyfin;

import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.*;

public final class JellyfinClient {
    public static final class AuthResult {
        public String accessToken;
        public String userId;
        public String serverId;
    }

    public static final class QuickConnectInit {
        public String secret;
        public String code;
    }

    public static String normalize(String url) {
        if (url == null) return "";
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    public static String probeServer(List<String> addresses) {
        for (String addr : addresses) {
            String base = normalize(addr);
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(base + "/System/Info/Public").openConnection();
                c.setConnectTimeout(3000);
                c.setReadTimeout(3000);
                if (c.getResponseCode() == 200) {
                    return base;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    private static String headers(String deviceId) {
        return "MediaBrowser Client=\"VagaboundTV\", Device=\"AndroidTV\", DeviceId=\"" + deviceId + "\", Version=\"0.6.9\"";
    }

    public static AuthResult authenticate(String base, String user, String pass, String deviceId) throws Exception {
        base = normalize(base);
        HttpURLConnection c = (HttpURLConnection) new URL(base + "/Users/AuthenticateByName").openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("Authorization", headers(deviceId));
        c.setDoOutput = true; // wait, setDoOutput(true)
        c.setDoOutput(true);

        JSONObject body = new JSONObject();
        body.put("Username", user);
        body.put("Pw", pass);

        try (OutputStream os = c.getOutputStream()) {
            os.write(body.toString().getBytes("UTF-8"));
        }

        int code = c.getResponseCode();
        if (code != 200) throw new IOException("Auth failed HTTP " + code);

        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();

        JSONObject json = new JSONObject(sb.toString());
        AuthResult res = new AuthResult();
        res.accessToken = json.optString("AccessToken");
        res.serverId = json.optString("ServerId");
        JSONObject u = json.optJSONObject("User");
        if (u != null) res.userId = u.optString("Id");
        return res;
    }

    public static QuickConnectInit initQuickConnect(String base) throws Exception {
        base = normalize(base);
        HttpURLConnection c = (HttpURLConnection) new URL(base + "/QuickConnect/Initiate").openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        c.setRequestProperty("Authorization", headers("vagabound-qc"));
        c.setDoOutput(true);

        int code = c.getResponseCode();
        if (code != 200) throw new IOException("QuickConnect init failed HTTP " + code);

        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();

        JSONObject json = new JSONObject(sb.toString());
        QuickConnectInit init = new QuickConnectInit();
        init.secret = json.optString("Secret");
        init.code = json.optString("Code");
        return init;
    }

    public static boolean pollQuickConnect(String base, String secret) throws Exception {
        base = normalize(base);
        HttpURLConnection c = (HttpURLConnection) new URL(base + "/QuickConnect/Connect?secret=" + URLEncoder.encode(secret, "UTF-8")).openConnection();
        c.setRequestMethod("GET");
        c.setConnectTimeout(5000);
        c.setReadTimeout(5000);

        if (c.getResponseCode() != 200) return false;
        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();

        JSONObject json = new JSONObject(sb.toString());
        return json.optBoolean("Authenticated", false);
    }
}
