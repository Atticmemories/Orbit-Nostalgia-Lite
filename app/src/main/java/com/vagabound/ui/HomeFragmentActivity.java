package com.vagabound.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.vagabound.R;
import com.vagabound.jellyfin.JellyfinRepository;
import org.json.JSONObject;
import java.util.List;

public class HomeFragmentActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);
        root.setBackgroundColor(0xFF0E0E0F);

        TextView tv = new TextView(this);
        tv.setText("Home Feed & Rails");
        tv.setTextColor(0xFFF59E0B);
        tv.setTextSize(22);
        root.addView(tv);

        setContentView(root);
    }
}
