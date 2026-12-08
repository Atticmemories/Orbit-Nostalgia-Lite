package org.daenyx.tv;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.content.SharedPreferences;
import androidx.media3.exoplayer.ExoPlayer;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Controller isolating live TV business logic, feeds, playback state machine,
 * and diagnostics from the Activity lifecycle per Task 6 requirements.
 */
@androidx.media3.common.util.UnstableApi
public final class LiveTvController {
    private final Activity activity;
    private final SharedPreferences prefs;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService feedsExecutor = Executors.newSingleThreadExecutor();
    private final TvDiagnostics diagnostics;
    private final PlaybackSessions liveSessions = new PlaybackSessions();

    public LiveTvController(Activity activity) {
        this.activity = activity;
        this.prefs = activity.getSharedPreferences("settings", Activity.MODE_PRIVATE);
        this.diagnostics = new TvDiagnostics(activity);
    }

    public SharedPreferences getPrefs() {
        return prefs;
    }

    public TvDiagnostics getDiagnostics() {
        return diagnostics;
    }

    public ExecutorService getFeedsExecutor() {
        return feedsExecutor;
    }

    public PlaybackSessions getLiveSessions() {
        return liveSessions;
    }

    public void release() {
        feedsExecutor.shutdownNow();
        liveSessions.close();
        if (diagnostics != null) {
            diagnostics.close();
        }
    }
}
