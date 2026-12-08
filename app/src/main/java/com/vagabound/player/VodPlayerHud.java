package com.vagabound.player;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class VodPlayerHud extends FrameLayout {
    public interface Actions {
        void togglePlayPause();
        void back();
    }

    private final TextView titleView;
    private final Button btnPlayPause;
    private boolean isPlaying = true;

    public VodPlayerHud(Context context, String title, Actions actions) {
        super(context);
        setBackgroundColor(Color.parseColor("#99000000"));

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        layout.setPadding(32, 16, 32, 16);

        titleView = new TextView(context);
        titleView.setText(title);
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(18);
        titleView.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        layout.addView(titleView);

        btnPlayPause = new Button(context);
        btnPlayPause.setText("Pause");
        btnPlayPause.setTextColor(Color.WHITE);
        btnPlayPause.setOnClickListener(v -> actions.togglePlayPause());
        layout.addView(btnPlayPause);

        Button btnBack = new Button(context);
        btnBack.setText("Back");
        btnBack.setTextColor(Color.WHITE);
        btnBack.setOnClickListener(v -> actions.back());
        layout.addView(btnBack);

        addView(layout, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
    }

    public void updatePlayState(boolean playing) {
        this.isPlaying = playing;
        btnPlayPause.setText(playing ? "Pause" : "Play");
    }
}
