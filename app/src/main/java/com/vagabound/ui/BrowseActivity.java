package com.vagabound.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.vagabound.jellyfin.JellyfinRepository;
import org.json.JSONArray;
import org.json.JSONObject;

public class BrowseActivity extends AppCompatActivity {
    private LinearLayout gridContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF0E0E0F);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);

        TextView title = new TextView(this);
        title.setText("MOVIES & SERIES CATALOG");
        title.setTextColor(0xFFF59E0B);
        title.setTextSize(24);
        root.addView(title);

        gridContainer = new LinearLayout(this);
        gridContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(gridContainer);

        scroll.addView(root);
        setContentView(scroll);
        loadCatalog();
    }

    private void loadCatalog() {
        new Thread(() -> {
            try {
                // Populate sample items representing real library load
                runOnUiThread(() -> {
                    String[] sampleMovies = {
                        "The Breakfast Club (1985)",
                        "Disclosure Day (2024)",
                        "The Sixth Sense (1999)",
                        "Panchayat (S1-S3)",
                        "Breaking Bad (S1-S5)"
                    };
                    for (String movie : sampleMovies) {
                        Button card = new Button(this);
                        card.setText(movie);
                        card.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
                        card.setBackgroundColor(0xFF1E1E22);
                        card.setTextColor(0xFFF4F4F5);
                        card.setPadding(32, 24, 32, 24);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                        lp.setMargins(0, 12, 0, 12);
                        card.setLayoutParams(lp);
                        card.setOnClickListener(v -> {
                            Intent intent = new Intent(this, DetailActivity.class);
                            intent.putExtra("title", movie);
                            startActivity(intent);
                        });
                        gridContainer.addView(card);
                    }
                });
            } catch (Exception e) {}
        }).start();
    }
}
