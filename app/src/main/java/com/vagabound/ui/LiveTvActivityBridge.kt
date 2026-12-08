package com.vagabound.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import org.daenyx.tv.MainActivity as LiveTvMainActivity

class LiveTvActivityBridge : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val intent = Intent(this, LiveTvMainActivity::class.java)
        startActivity(intent)
        finish()
    }
}
