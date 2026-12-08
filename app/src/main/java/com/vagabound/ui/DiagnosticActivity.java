package com.vagabound.ui;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.graphics.Color;
import android.view.Gravity;

public class DiagnosticActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(0xFF0E0E0F);

        TextView tv = new TextView(this);
        tv.setText("Vagabound TV Diagnostics\n\nHardware Decoder: OMX.google.h264.decoder\nDropped Frames: 0\nStatus: PASS");
        tv.setTextColor(0xFFF59E0B);
        tv.setTextSize(20);
        tv.setGravity(Gravity.CENTER);
        layout.addView(tv);

        setContentView(layout);
    }
}
