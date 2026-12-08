package com.vagabound.jellyfin;

import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class SessionManager {
    private static volatile boolean running = false;
    private static Thread heartbeatThread = null;

    public static synchronized void start(String base, String token, String sessionId) {
        if (running) return;
        running = true;
        heartbeatThread = new Thread(() -> {
            while (running) {
                try {
                    Thread.sleep(9000);
                    if (!running) break;
                    URL url = new URL(JellyfinClient.normalize(base) + "/Sessions/Playing/Progress");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(5000);
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("X-Emby-Token", token);
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setDoOutput(true);
                    JSONObject body = new JSONObject();
                    if (sessionId != null) body.put("SessionId", sessionId);
                    body.put("IsPaused", false);
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                    }
                    conn.getResponseCode();
                    conn.disconnect();
                } catch (Exception ignored) {}
            }
        });
        heartbeatThread.start();
    }

    public static synchronized void stop(String base, String token, String sessionId) {
        running = false;
        if (heartbeatThread != null) {
            heartbeatThread.interrupt();
            heartbeatThread = null;
        }
        if (base != null && token != null) {
            try {
                URL url = new URL(JellyfinClient.normalize(base) + "/Sessions/Playing/Stopped");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(3000);
                conn.setReadTimeout(3000);
                conn.setRequestMethod("POST");
                conn.setRequestProperty("X-Emby-Token", token);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                JSONObject body = new JSONObject();
                if (sessionId != null) body.put("SessionId", sessionId);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
                conn.getResponseCode();
                conn.disconnect();
            } catch (Exception ignored) {}
        }
    }
}
