package com.vagabound.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class BrowseActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        root.setBackgroundColor(0xFF0E0E0F);

        TextView titleView = new TextView(this);
        titleView.setText("Movies & Series Browse");
        titleView.setTextColor(0xFFF59E0B);
        titleView.setTextSize(24);
        titleView.setPadding(0, 0, 0, 24);
        root.addView(titleView);

        Button sampleItem = new Button(this);
        sampleItem.setText("Sample Movie: Big Buck Bunny (Click for Detail)");
        sampleItem.setOnClickListener(v -> {
            Intent intent = new Intent(this, DetailActivity.class);
            intent.putExtra("title", "Big Buck Bunny");
            intent.putExtra("stream_url", "http://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4");
            startActivity(intent);
        });
        root.addView(sampleItem);

        setContentView(root);
    }
}
