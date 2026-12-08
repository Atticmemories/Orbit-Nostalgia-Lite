package com.vagabound.ui;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class SettingsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setText("Settings & Support");
        tv.setTextColor(0xFFF4F4F5);
        tv.setTextSize(24);
        setContentView(tv);
    }
}
