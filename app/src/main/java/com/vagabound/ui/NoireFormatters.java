package com.vagabound.ui;

import com.vagabound.jellyfin.JellyfinRepository;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Locale;

public final class NoireFormatters {
    private NoireFormatters() {}

    public static String formatRuntime(long ticks) {
        if (ticks <= 0) return "";
        long totalMinutes = ticks / 600_000_000L;
        long hours = totalMinutes / 60;
        long mins = totalMinutes % 60;
        if (hours > 0) return String.format(Locale.US, "%dh %dm", hours, mins);
        return String.format(Locale.US, "%dm", Math.max(1, mins));
    }

    public static String formatRemaining(long runTimeTicks, long playbackPositionTicks) {
        if (runTimeTicks <= 0) return "Resume";
        long remTicks = Math.max(0, runTimeTicks - playbackPositionTicks);
        long remMin = Math.max(1, remTicks / 600_000_000L);
        return remMin + "m left";
    }

    public static String extractStreamSpec(JSONObject item) {
        JSONArray sources = item.optJSONArray("MediaSources");
        if (sources == null || sources.length() == 0) return "DIRECT PLAY";
        JSONObject src = sources.optJSONObject(0);
        if (src == null) return "DIRECT PLAY";
        JSONArray streams = src.optJSONArray("MediaStreams");
        if (streams == null) return "DIRECT PLAY";

        String res = "";
        String vCodec = "";
        String aCodec = "";
        for (int i = 0; i < streams.length(); i++) {
            JSONObject s = streams.optJSONObject(i);
            if (s == null) continue;
            String type = s.optString("Type", "");
            if ("Video".equalsIgnoreCase(type) && vCodec.isEmpty()) {
                int h = s.optInt("Height", 0);
                if (h >= 2000) res = "4K";
                else if (h >= 1000) res = "1080p";
                else if (h >= 700) res = "720p";
                else if (h > 0) res = h + "p";
                vCodec = s.optString("Codec", "").toUpperCase(Locale.US);
            } else if ("Audio".equalsIgnoreCase(type) && aCodec.isEmpty()) {
                String c = s.optString("Codec", "").toUpperCase(Locale.US);
                int ch = s.optInt("Channels", 2);
                aCodec = ch >= 6 ? (c + " 5.1") : c;
            }
        }
        StringBuilder sb = new StringBuilder();
        if (!res.isEmpty()) sb.append(res);
        if (!vCodec.isEmpty()) {
            if (sb.length() > 0) sb.append(" ");
            sb.append(vCodec);
        }
        if (!aCodec.isEmpty()) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(aCodec);
        }
        return sb.length() > 0 ? sb.toString() : "DIRECT PLAY";
    }

    public static String resolvePrimaryUrl(JellyfinRepository repo, JSONObject item) {
        if (repo == null || item == null) return null;
        String id = item.optString("Id", "");
        JSONObject tags = item.optJSONObject("ImageTags");
        String tag = tags != null ? tags.optString("Primary", "") : "";
        if (tag.isEmpty()) {
            String seriesId = item.optString("SeriesId", "");
            String seriesTag = item.optString("SeriesPrimaryImageTag", "");
            if (!seriesId.isEmpty() && !seriesTag.isEmpty()) {
                return repo.getImageUrl(seriesId, seriesTag);
            }
        }
        return repo.getImageUrl(id, tag);
    }

    public static String resolveLandscapeUrl(JellyfinRepository repo, JSONObject item) {
        if (repo == null || item == null) return null;
        String id = item.optString("Id", "");
        JSONObject tags = item.optJSONObject("ImageTags");
        if (tags != null) {
            String thumb = tags.optString("Thumb", "");
            if (!thumb.isEmpty()) return repo.getThumbUrl(id, thumb);
        }
        JSONArray backdrops = item.optJSONArray("BackdropImageTags");
        if (backdrops != null && backdrops.length() > 0) {
            return repo.getBackdropUrl(id, backdrops.optString(0));
        }
        String parentBackdropId = item.optString("ParentBackdropItemId", "");
        JSONArray parentTags = item.optJSONArray("ParentBackdropImageTags");
        if (!parentBackdropId.isEmpty() && parentTags != null && parentTags.length() > 0) {
            return repo.getBackdropUrl(parentBackdropId, parentTags.optString(0));
        }
        return resolvePrimaryUrl(repo, item);
    }

    public static String resolveBackdropUrl(JellyfinRepository repo, JSONObject item) {
        if (repo == null || item == null) return null;
        String id = item.optString("Id", "");
        JSONArray backdrops = item.optJSONArray("BackdropImageTags");
        if (backdrops != null && backdrops.length() > 0) {
            return repo.getBackdropUrl(id, backdrops.optString(0));
        }
        String parentBackdropId = item.optString("ParentBackdropItemId", "");
        JSONArray parentTags = item.optJSONArray("ParentBackdropImageTags");
        if (!parentBackdropId.isEmpty() && parentTags != null && parentTags.length() > 0) {
            return repo.getBackdropUrl(parentBackdropId, parentTags.optString(0));
        }
        return null;
    }
}
