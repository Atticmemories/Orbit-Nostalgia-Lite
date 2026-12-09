package com.vagabound.jellyfin;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import java.util.ArrayList;
import java.util.List;

public final class ServerSessionStore {
    private static final String PREFS = "vagabound_jellyfin_session";
    private static final String KEY_PRIMARY_URL = "primary_url";
    private static final String KEY_FALLBACK_URL = "fallback_url";
    private static final String KEY_ACTIVE_URL = "active_url";
    private static final String KEY_ACCESS_TOKEN = "access_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_SERVER_ID = "server_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_SUBTITLE_MODE = "subtitle_mode";
    private static final String KEY_QUALITY_CEILING = "quality_ceiling";
    private static final String KEY_DECODER_MODE = "decoder_mode";
    private static final String KEY_AUTOPLAY_NEXT = "autoplay_next";

    public static final String DEFAULT_PRIMARY = "http://10.42.0.1:8096";
    public static final String DEFAULT_FALLBACK = "http://192.168.1.15:8096";

    private final SharedPreferences prefs;
    private final String deviceId;

    public ServerSessionStore(Context context) {
        Context appCtx = context.getApplicationContext();
        this.prefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String androidId = Settings.Secure.getString(appCtx.getContentResolver(), Settings.Secure.ANDROID_ID);
        this.deviceId = (androidId != null && !androidId.isEmpty()) ? ("vagabound-" + androidId) : "vagabound-daenyx-tv";
    }

    public String getDeviceId() { return deviceId; }

    public String getPrimaryUrl() {
        return JellyfinClient.normalize(prefs.getString(KEY_PRIMARY_URL, DEFAULT_PRIMARY));
    }

    public String getFallbackUrl() {
        return JellyfinClient.normalize(prefs.getString(KEY_FALLBACK_URL, DEFAULT_FALLBACK));
    }

    public void setServerUrls(String primary, String fallback) {
        prefs.edit()
                .putString(KEY_PRIMARY_URL, JellyfinClient.normalize(primary))
                .putString(KEY_FALLBACK_URL, JellyfinClient.normalize(fallback))
                .apply();
    }

    public List<String> getCandidateUrls() {
        List<String> list = new ArrayList<>();
        String active = getActiveUrl();
        String p = getPrimaryUrl();
        String f = getFallbackUrl();
        if (!active.isEmpty()) list.add(active);
        if (!p.isEmpty() && !list.contains(p)) list.add(p);
        if (!f.isEmpty() && !list.contains(f)) list.add(f);
        return list;
    }

    public String getActiveUrl() {
        String active = prefs.getString(KEY_ACTIVE_URL, "");
        return active.isEmpty() ? getPrimaryUrl() : JellyfinClient.normalize(active);
    }

    public void setActiveUrl(String url) {
        prefs.edit().putString(KEY_ACTIVE_URL, JellyfinClient.normalize(url)).apply();
    }

    public boolean isAuthenticated() {
        String token = getAccessToken();
        String user = getUserId();
        return token != null && !token.isEmpty() && user != null && !user.isEmpty();
    }

    public String getAccessToken() { return prefs.getString(KEY_ACCESS_TOKEN, ""); }
    public String getUserId() { return prefs.getString(KEY_USER_ID, ""); }
    public String getUsername() { return prefs.getString(KEY_USERNAME, "Ananta"); }

    public String getSubtitleMode() { return prefs.getString(KEY_SUBTITLE_MODE, "Client (libass / PGS)"); }
    public void setSubtitleMode(String mode) { prefs.edit().putString(KEY_SUBTITLE_MODE, mode).apply(); }

    public String getQualityCeiling() { return prefs.getString(KEY_QUALITY_CEILING, "1080p Direct"); }
    public void setQualityCeiling(String q) { prefs.edit().putString(KEY_QUALITY_CEILING, q).apply(); }

    public String getDecoderMode() { return prefs.getString(KEY_DECODER_MODE, "Hardware (MediaCodec)"); }
    public void setDecoderMode(String m) { prefs.edit().putString(KEY_DECODER_MODE, m).apply(); }

    public boolean isAutoPlayNext() { return prefs.getBoolean(KEY_AUTOPLAY_NEXT, true); }
    public void setAutoPlayNext(boolean enabled) { prefs.edit().putBoolean(KEY_AUTOPLAY_NEXT, enabled).apply(); }

    public void saveAuth(String activeUrl, JellyfinClient.AuthResult auth, String username) {
        prefs.edit()
                .putString(KEY_ACTIVE_URL, JellyfinClient.normalize(activeUrl))
                .putString(KEY_ACCESS_TOKEN, auth.accessToken != null ? auth.accessToken : "")
                .putString(KEY_USER_ID, auth.userId != null ? auth.userId : "")
                .putString(KEY_SERVER_ID, auth.serverId != null ? auth.serverId : "")
                .putString(KEY_USERNAME, username != null ? username : "Ananta")
                .apply();
    }

    public void clearAuth() {
        prefs.edit()
                .remove(KEY_ACCESS_TOKEN)
                .remove(KEY_USER_ID)
                .remove(KEY_SERVER_ID)
                .apply();
    }

    public String resolveReachableServer() {
        String reachable = JellyfinClient.probeServer(getCandidateUrls());
        if (reachable != null && !reachable.isEmpty()) {
            setActiveUrl(reachable);
        }
        return reachable;
    }

    public JellyfinRepository createRepository() {
        if (!isAuthenticated()) return null;
        return new JellyfinRepository(getActiveUrl(), getAccessToken(), getUserId());
    }
}
