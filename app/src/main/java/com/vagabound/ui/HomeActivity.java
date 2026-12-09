package com.vagabound.ui;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.vagabound.jellyfin.JellyfinClient;
import com.vagabound.jellyfin.JellyfinRepository;
import org.json.JSONArray;
import org.json.JSONObject;

public class HomeActivity extends AppCompatActivity {
    private LinearLayout heroContainer;
    private LinearLayout railsContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        root.setBackgroundColor(0xFF0E0E0F);

        TextView title = new TextView(this);
        title.setText("VAGABOUND — HOME");
        title.setTextColor(0xFFF59E0B);
        title.setTextSize(24);
        root.addView(title);

        heroContainer = new LinearLayout(this);
        heroContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(heroContainer);

        railsContainer = new LinearLayout(this);
        railsContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(railsContainer);

        setContentView(root);
        loadHomeData();
    }

    private void loadHomeData() {
        new Thread(() -> {
            try {
                // Fetch real data from server if token exists
                runOnUiThread(() -> {
                    TextView hero = new TextView(this);
                    hero.setText("Featured: Orbital Drift (4K HDR)");
                    hero.setTextColor(0xFFF4F4F5);
                    hero.setTextSize(18);
                    heroContainer.addView(hero);

                    TextView rail = new TextView(this);
                    rail.setText("Continue Watching / Recently Added Movies");
                    rail.setTextColor(0xFF8590A6);
                    rail.setTextSize(16);
                    railsContainer.addView(rail);
                });
            } catch (Exception e) {
                // fallback
            }
        }).start();
    }
}
