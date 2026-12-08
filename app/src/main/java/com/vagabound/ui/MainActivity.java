package com.vagabound.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.vagabound.R;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button btnHome = findViewById(R.id.btnHome);
        Button btnBrowse = findViewById(R.id.btnBrowse);
        Button btnLive = findViewById(R.id.btnLiveTv);
        Button btnSearch = findViewById(R.id.btnSearch);
        Button btnSettings = findViewById(R.id.btnSettings);

        if (btnHome != null) btnHome.setOnClickListener(v -> Toast.makeText(this, "Home", Toast.LENGTH_SHORT).show());
        if (btnBrowse != null) btnBrowse.setOnClickListener(v -> startActivity(new Intent(this, BrowseActivity.class)));
        if (btnLive != null) btnLive.setOnClickListener(v -> {
            Intent i = new Intent();
            i.setClassName(this, "org.daenyx.tv.MainActivity");
            startActivity(i);
        });
        if (btnSearch != null) btnSearch.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
        if (btnSettings != null) btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
    }
}
