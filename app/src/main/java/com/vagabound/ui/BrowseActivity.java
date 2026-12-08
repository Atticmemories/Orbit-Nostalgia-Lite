package com.vagabound.ui;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class BrowseActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setText("Movies & Series Browse");
        tv.setTextColor(0xFFF4F4F5);
        tv.setTextSize(24);
        setContentView(tv);
    }
}
