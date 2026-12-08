package com.vagabound.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.vagabound.player.VodPlayerActivity;

public class DetailActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        root.setBackgroundColor(0xFF0E0E0F);

        String title = getIntent().getStringExtra("title");
        String streamUrl = getIntent().getStringExtra("stream_url");

        TextView titleView = new TextView(this);
        titleView.setText(title != null ? title : "Detail View");
        titleView.setTextColor(0xFFF4F4F5);
        titleView.setTextSize(26);
        titleView.setPadding(0, 0, 0, 16);
        root.addView(titleView);

        Button playBtn = new Button(this);
        playBtn.setText("Play Item");
        playBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, VodPlayerActivity.class);
            intent.putExtra("stream_url", streamUrl != null ? streamUrl : "http://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4");
            startActivity(intent);
        });
        root.addView(playBtn);

        setContentView(root);
    }
}
