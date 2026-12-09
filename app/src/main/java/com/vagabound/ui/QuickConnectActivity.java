package com.vagabound.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.vagabound.R;
import com.vagabound.jellyfin.JellyfinClient;
import com.vagabound.jellyfin.ServerSessionStore;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class QuickConnectActivity extends AppCompatActivity {
    public static final String EXTRA_FORCE_SETUP = "force_setup";

    private ServerSessionStore sessionStore;
    private ExecutorService executor;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private TextView tvServerStatus;
    private TextView tvQuickConnectCode;
    private TextView tvQcSubStatus;
    private TextView btnToggleManual;
    private LinearLayout panelQuickConnectCode;
    private LinearLayout panelManualForm;
    private EditText etServerPrimary;
    private EditText etServerFallback;
    private EditText etUsername;
    private EditText etPassword;

    private volatile boolean pollingActive = false;
    private String activeBaseUrl;
    private String currentSecret;
    private boolean manualMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionStore = new ServerSessionStore(this);
        executor = Executors.newSingleThreadExecutor();

        setContentView(R.layout.activity_quick_connect);

        tvServerStatus = findViewById(R.id.tvQcServerStatus);
        tvQuickConnectCode = findViewById(R.id.tvQuickConnectCode);
        tvQcSubStatus = findViewById(R.id.tvQcSubStatus);
        btnToggleManual = findViewById(R.id.btnToggleManual);
        panelQuickConnectCode = findViewById(R.id.panelQuickConnectCode);
        panelManualForm = findViewById(R.id.panelManualForm);
        etServerPrimary = findViewById(R.id.etServerPrimary);
        etServerFallback = findViewById(R.id.etServerFallback);
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);

        etServerPrimary.setText(sessionStore.getPrimaryUrl());
        etServerFallback.setText(sessionStore.getFallbackUrl());

        TextView btnRefreshCode = findViewById(R.id.btnRefreshCode);
        TextView btnSubmitManual = findViewById(R.id.btnSubmitManualLogin);
        TextView btnSkipLiveTv = findViewById(R.id.btnSkipToLiveTv);

        btnRefreshCode.setOnClickListener(v -> startQuickConnectFlow());
        btnToggleManual.setOnClickListener(v -> toggleMode());
        btnSubmitManual.setOnClickListener(v -> performManualLogin());
        btnSkipLiveTv.setOnClickListener(v -> {
            Intent i = new Intent();
            i.setClassName(this, "org.daenyx.tv.MainActivity");
            startActivity(i);
        });

        btnRefreshCode.requestFocus();
        startQuickConnectFlow();
    }

    private void toggleMode() {
        manualMode = !manualMode;
        if (manualMode) {
            pollingActive = false;
            panelQuickConnectCode.setVisibility(View.GONE);
            panelManualForm.setVisibility(View.VISIBLE);
            btnToggleManual.setText("Use Quick Connect");
            etServerPrimary.requestFocus();
        } else {
            panelManualForm.setVisibility(View.GONE);
            panelQuickConnectCode.setVisibility(View.VISIBLE);
            btnToggleManual.setText("Manual / Server IP");
            startQuickConnectFlow();
        }
    }

    private void startQuickConnectFlow() {
        pollingActive = false;
        tvServerStatus.setText("● PROBING SERVERS...");
        tvServerStatus.setTextColor(getResources().getColor(R.color.noire_accent_amber));
        tvQuickConnectCode.setText("--- ---");
        tvQcSubStatus.setText("Checking 10.42.0.1:8096 and 192.168.1.15:8096...");

        executor.execute(() -> {
            String reachable = sessionStore.resolveReachableServer();
            if (reachable == null) {
                mainHandler.post(() -> {
                    tvServerStatus.setText("● SERVER UNREACHABLE");
                    tvServerStatus.setTextColor(getResources().getColor(R.color.noire_accent_crimson));
                    tvQcSubStatus.setText("No Jellyfin host responded. Check Server IPs or open Live TV.");
                });
                return;
            }
            activeBaseUrl = reachable;
            mainHandler.post(() -> {
                tvServerStatus.setText("● CONNECTED: " + reachable.replace("http://", ""));
                tvServerStatus.setTextColor(getResources().getColor(R.color.noire_accent_emerald));
            });

            try {
                JellyfinClient.QuickConnectResult init = JellyfinClient.initQuickConnect(reachable, sessionStore.getDeviceId());
                currentSecret = init.secret;
                String formattedCode = formatCode(init.code);
                mainHandler.post(() -> {
                    tvQuickConnectCode.setText(formattedCode);
                    tvQcSubStatus.setText("Waiting for authorization on Jellyfin...");
                });
                pollingActive = true;
                pollLoop();
            } catch (Exception e) {
                mainHandler.post(() -> {
                    tvQcSubStatus.setText("Quick Connect unavailable (" + e.getMessage() + "). Use Manual Login.");
                });
            }
        });
    }

    private void pollLoop() {
        while (pollingActive && !isFinishing() && !isDestroyed()) {
            try {
                Thread.sleep(2500);
                if (!pollingActive) break;
                JellyfinClient.QuickConnectResult poll = JellyfinClient.pollQuickConnect(activeBaseUrl, currentSecret);
                if (poll.authenticated) {
                    pollingActive = false;
                    JellyfinClient.AuthResult auth = JellyfinClient.authenticateWithQuickConnect(
                            activeBaseUrl, currentSecret, sessionStore.getDeviceId());
                    sessionStore.saveAuth(activeBaseUrl, auth, "Ananta");
                    mainHandler.post(this::finishAndOpenMain);
                    return;
                }
            } catch (Exception ignored) {
            }
        }
    }

    private void performManualLogin() {
        String p = etServerPrimary.getText().toString().trim();
        String f = etServerFallback.getText().toString().trim();
        String user = etUsername.getText().toString().trim();
        String pass = etPassword.getText().toString();

        if (!p.isEmpty() || !f.isEmpty()) {
            sessionStore.setServerUrls(p, f);
        }
        tvServerStatus.setText("● SIGNING IN...");
        tvServerStatus.setTextColor(getResources().getColor(R.color.noire_accent_amber));

        executor.execute(() -> {
            String reachable = sessionStore.resolveReachableServer();
            if (reachable == null) {
                mainHandler.post(() -> {
                    tvServerStatus.setText("● SERVER UNREACHABLE");
                    tvServerStatus.setTextColor(getResources().getColor(R.color.noire_accent_crimson));
                });
                return;
            }
            try {
                JellyfinClient.AuthResult auth = JellyfinClient.authenticate(
                        reachable, user, pass, sessionStore.getDeviceId());
                sessionStore.saveAuth(reachable, auth, user);
                mainHandler.post(this::finishAndOpenMain);
            } catch (Exception e) {
                mainHandler.post(() -> {
                    tvServerStatus.setText("● AUTH FAILED: " + e.getMessage());
                    tvServerStatus.setTextColor(getResources().getColor(R.color.noire_accent_crimson));
                });
            }
        });
    }

    private void finishAndOpenMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private static String formatCode(String code) {
        if (code == null || code.length() != 6) return code != null ? code : "--- ---";
        return code.substring(0, 3) + " " + code.substring(3);
    }

    @Override
    protected void onDestroy() {
        pollingActive = false;
        if (executor != null) executor.shutdownNow();
        super.onDestroy();
    }
}
