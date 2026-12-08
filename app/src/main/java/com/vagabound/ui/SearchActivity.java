package com.vagabound.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class SearchActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        root.setBackgroundColor(0xFF0E0E0F);

        TextView titleView = new TextView(this);
        titleView.setText("Search Library");
        titleView.setTextColor(0xFFF59E0B);
        titleView.setTextSize(24);
        titleView.setPadding(0, 0, 0, 24);
        root.addView(titleView);

        EditText searchBox = new EditText(this);
        searchBox.setHint("Search movies, series, actors...");
        searchBox.setHintTextColor(0xFF8590A6);
        searchBox.setTextColor(0xFFF4F4F5);
        root.addView(searchBox);

        Button searchBtn = new Button(this);
        searchBtn.setText("Search");
        searchBtn.setOnClickListener(v -> {
            Toast.makeText(this, "Searching: " + searchBox.getText().toString(), Toast.LENGTH_SHORT).show();
        });
        root.addView(searchBtn);

        setContentView(root);
    }
}
