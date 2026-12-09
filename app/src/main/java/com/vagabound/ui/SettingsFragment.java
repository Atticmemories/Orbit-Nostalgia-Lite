package com.vagabound.ui;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.vagabound.R;
import com.vagabound.jellyfin.ServerSessionStore;
import java.util.Arrays;
import java.util.List;

public class SettingsFragment extends Fragment {
    private ServerSessionStore store;
    private TextView catPlayback, catAudioSub, catSources, catLiveTv;
    private List<TextView> categoryTabs;
    private LinearLayout detailContainer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        store = new ServerSessionStore(requireContext());

        catPlayback = view.findViewById(R.id.catPlayback);
        catAudioSub = view.findViewById(R.id.catAudioSub);
        catSources = view.findViewById(R.id.catSources);
        catLiveTv = view.findViewById(R.id.catLiveTv);
        detailContainer = view.findViewById(R.id.settingsDetailContainer);

        categoryTabs = Arrays.asList(catPlayback, catAudioSub, catSources, catLiveTv);
        for (TextView tab : categoryTabs) {
            NoireMotion.attachFocusScale(tab, 1.03f);
        }

        catPlayback.setOnClickListener(v -> selectCategory(catPlayback, "PLAYBACK"));
        catAudioSub.setOnClickListener(v -> selectCategory(catAudioSub, "AUDIO"));
        catSources.setOnClickListener(v -> selectCategory(catSources, "SOURCES"));
        catLiveTv.setOnClickListener(v -> selectCategory(catLiveTv, "LIVETV"));

        selectCategory(catPlayback, "PLAYBACK");
    }

    private void selectCategory(TextView selected, String key) {
        for (TextView tab : categoryTabs) {
            boolean active = (tab == selected);
            tab.setSelected(active);
            tab.setTextColor(getResources().getColor(
                    active ? R.color.noire_on_brand_white : R.color.noire_on_surface));
        }
        detailContainer.removeAllViews();

        if ("PLAYBACK".equals(key)) {
            addSettingRow("Quality Ceiling", "Direct play is default on ethernet; cap only if link degrades",
                    store.getQualityCeiling(), btn -> {
                        String cur = store.getQualityCeiling();
                        String next = "1080p Direct".equals(cur) ? "720p Transcode" : "1080p Direct";
                        store.setQualityCeiling(next);
                        btn.setText(next);
                    });

            addSettingRow("Hardware Decoder", "MediaCodec hardware decode for H.264 / HEVC on Daenyx",
                    store.getDecoderMode(), btn -> {
                        String cur = store.getDecoderMode();
                        String next = cur.startsWith("Hardware") ? "Software Fallback" : "Hardware (MediaCodec)";
                        store.setDecoderMode(next);
                        btn.setText(next);
                    });

            addSettingRow("Auto-Play Next Episode", "Automatically start the next episode after credits",
                    store.isAutoPlayNext() ? "ON" : "OFF", btn -> {
                        boolean next = !store.isAutoPlayNext();
                        store.setAutoPlayNext(next);
                        btn.setText(next ? "ON" : "OFF");
                    });

            addSettingRow("Clear Image Cache", "Evict cached RGB_565 posters & backdrops from RAM",
                    "Clear Cache", btn -> {
                        NoireImageLoader.trimMemory();
                        Toast.makeText(requireContext(), "Image cache cleared", Toast.LENGTH_SHORT).show();
                    });

        } else if ("AUDIO".equals(key)) {
            addSettingRow("Default Subtitle Renderer", "Client libass 0.17.3 / PGS bitmap decode vs server burn-in",
                    store.getSubtitleMode(), btn -> {
                        String cur = store.getSubtitleMode();
                        String next = cur.startsWith("Client") ? "Server Burn-In" : "Client (libass / PGS)";
                        store.setSubtitleMode(next);
                        btn.setText(next);
                    });

            addSettingRow("5.1 Surround Downmix", "Downmix multi-channel AC3/EAC3 to TV stereo on device",
                    "libVLC Stereo 2.0", btn ->
                            Toast.makeText(requireContext(), "Device stereo downmix active", Toast.LENGTH_SHORT).show());

        } else if ("SOURCES".equals(key)) {
            addSettingRow("Active Jellyfin Endpoint",
                    "Primary: " + store.getPrimaryUrl() + "  ·  Fallback: " + store.getFallbackUrl(),
                    store.getActiveUrl().replace("http://", ""), btn -> openQuickConnect());

            addSettingRow("Quick Connect & Server IPs", "Re-authorize via 6-digit code or edit server addresses",
                    "Configure", btn -> openQuickConnect());

            addSettingRow("Sign Out", "Signed in as " + store.getUsername(),
                    "Sign Out", btn -> {
                        store.clearAuth();
                        Intent i = new Intent(requireContext(), QuickConnectActivity.class);
                        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(i);
                        requireActivity().finish();
                    });

        } else {
            addSettingRow("Daenyx Hardware & Green-Line Diagnostic",
                    "Test resolution classes and verify dropped frames & decoder name",
                    "Run Diagnostic", btn ->
                            startActivity(new Intent(requireContext(), DiagnosticActivity.class)));

            addSettingRow("Live TV Module (NostalgiaTV)",
                    "Frozen playback engine on port :19850",
                    "Open Live TV", btn -> {
                        Intent i = new Intent();
                        i.setClassName(requireContext(), "org.daenyx.tv.MainActivity");
                        startActivity(i);
                    });
        }

        detailContainer.setAlpha(0.2f);
        detailContainer.setTranslationX(12f);
        detailContainer.animate()
                .alpha(1.0f)
                .translationX(0f)
                .setDuration(160)
                .start();
    }

    private void openQuickConnect() {
        Intent i = new Intent(requireContext(), QuickConnectActivity.class);
        i.putExtra(QuickConnectActivity.EXTRA_FORCE_SETUP, true);
        startActivity(i);
    }

    private void addSettingRow(String title, String subtitle, String actionLabel, ActionHandler handler) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 18, 0, 18);

        LinearLayout textCol = new LinearLayout(requireContext());
        textCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.rightMargin = 20;

        TextView tvTitle = new TextView(requireContext());
        tvTitle.setText(title);
        tvTitle.setTextColor(getResources().getColor(R.color.noire_on_surface));
        tvTitle.setTextSize(16);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        textCol.addView(tvTitle);

        TextView tvSub = new TextView(requireContext());
        tvSub.setText(subtitle);
        tvSub.setTextColor(getResources().getColor(R.color.noire_on_surface_variant));
        tvSub.setTextSize(13);
        tvSub.setPadding(0, 4, 0, 0);
        textCol.addView(tvSub);

        TextView btn = new TextView(requireContext());
        btn.setText(actionLabel);
        btn.setTextSize(13);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setTextColor(getResources().getColor(R.color.noire_on_surface));
        btn.setBackgroundResource(R.drawable.bg_noire_btn_secondary);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(24, 0, 24, 0);
        btn.setFocusable(true);
        btn.setFocusableInTouchMode(true);
        NoireMotion.attachFocusScale(btn, 1.05f);
        btn.setOnClickListener(v -> handler.onClick(btn));

        row.addView(textCol, tlp);
        int h = (int) (40 * getResources().getDisplayMetrics().density);
        row.addView(btn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, h));

        detailContainer.addView(row);

        View divider = new View(requireContext());
        divider.setBackgroundColor(getResources().getColor(R.color.noire_divider_subtle));
        detailContainer.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
    }

    private interface ActionHandler {
        void onClick(TextView button);
    }
}
