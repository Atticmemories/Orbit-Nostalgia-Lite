package com.vagabound.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class SettingsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        root.setBackgroundColor(0xFF0E0E0F);

        TextView titleView = new TextView(this);
        titleView.setText("Settings & Preferences");
        titleView.setTextColor(0xFFF59E0B);
        titleView.setTextSize(24);
        titleView.setPadding(0, 0, 0, 24);
        root.addView(titleView);

        TextView serverInfo = new TextView(this);
        serverInfo.setText("Jellyfin Server: Connected\nUser: Default\nVersion: Vagabound v1.0 (Android 7 API 24)");
        serverInfo.setTextColor(0xFFF4F4F5);
        serverInfo.setTextSize(16);
        root.addView(serverInfo);

        setContentView(root);
    }
}
