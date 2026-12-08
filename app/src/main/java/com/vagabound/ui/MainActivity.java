package com.vagabound.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.vagabound.R;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button btnLive = findViewById(R.id.btnLiveTv);
        if (btnLive != null) {
            btnLive.setOnClickListener(v -> {
                Intent i = new Intent();
                i.setClassName(this, "org.daenyx.tv.MainActivity");
                startActivity(i);
            });
        }
    }
}
