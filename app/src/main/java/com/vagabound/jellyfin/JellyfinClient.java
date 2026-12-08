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

    public static final class QuickConnectResult {
        public boolean authenticated;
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
        c.setDoOutput(true);

        JSONObject body = new JSONObject();
        try {
            body.put("Username", user);
            body.put("Pw", pass);
        } catch (org.json.JSONException e) {
            throw new IOException(e);
        }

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

    public static QuickConnectResult initQuickConnect(String base, String deviceId) throws Exception {
        base = normalize(base);
        HttpURLConnection c = (HttpURLConnection) new URL(base + "/QuickConnect/Initiate").openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        c.setRequestProperty("Authorization", headers(deviceId));
        c.setDoOutput(true);

        int code = c.getResponseCode();
        if (code != 200) throw new IOException("QuickConnect init failed HTTP " + code);

        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();

        JSONObject json = new JSONObject(sb.toString());
        QuickConnectResult res = new QuickConnectResult();
        res.authenticated = json.optBoolean("Authenticated", false);
        res.secret = json.optString("Secret");
        res.code = json.optString("Code");
        return res;
    }

    public static QuickConnectResult pollQuickConnect(String base, String secret) throws Exception {
        base = normalize(base);
        HttpURLConnection c = (HttpURLConnection) new URL(base + "/QuickConnect/Connect?secret=" + URLEncoder.encode(secret, "UTF-8")).openConnection();
        c.setRequestMethod("GET");
        c.setConnectTimeout(5000);
        c.setReadTimeout(5000);

        if (c.getResponseCode() != 200) {
            QuickConnectResult r = new QuickConnectResult();
            r.authenticated = false;
            return r;
        }
        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();

        JSONObject json = new JSONObject(sb.toString());
        QuickConnectResult res = new QuickConnectResult();
        res.authenticated = json.optBoolean("Authenticated", false);
        res.secret = json.optString("Secret");
        res.code = json.optString("Code");
        return res;
    }

    public static AuthResult authenticateWithQuickConnect(String base, String secret, String deviceId) throws Exception {
        base = normalize(base);
        HttpURLConnection c = (HttpURLConnection) new URL(base + "/Users/AuthenticateWithQuickConnect").openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("Authorization", headers(deviceId));
        c.setDoOutput(true);

        JSONObject body = new JSONObject();
        try {
            body.put("Secret", secret);
        } catch (org.json.JSONException e) {
            throw new IOException(e);
        }

        try (OutputStream os = c.getOutputStream()) {
            os.write(body.toString().getBytes("UTF-8"));
        }

        int code = c.getResponseCode();
        if (code != 200) throw new IOException("QC Auth failed HTTP " + code);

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
}
