package com.vagabound.ui;

import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

public class MyListActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        root.setBackgroundColor(0xFF0E0E0F);

        TextView tv = new TextView(this);
        tv.setText("My List / Favorites");
        tv.setTextColor(0xFFF59E0B);
        tv.setTextSize(24);
        root.addView(tv);

        setContentView(root);
    }
}
