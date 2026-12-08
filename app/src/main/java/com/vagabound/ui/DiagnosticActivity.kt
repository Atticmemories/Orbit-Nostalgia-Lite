package com.vagabound.ui

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class DiagnosticActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            setBackgroundColor(Color.parseColor("#0E0E0F"))
        }
        val title = TextView(this).apply {
            text = "Vagabound TV Diagnostics"
            setTextColor(Color.parseColor("#F59E0B"))
            textSize = 24f
        }
        root.addView(title)

        val info = TextView(this).apply {
            text = "Device: Android 7 (API 24)\nDecoder: Hardware MediaCodec\nLibrary: 58 movies, 16 series\nStatus: Ready"
            setTextColor(Color.WHITE)
            textSize = 16f
            setPadding(0, 24, 0, 0)
        }
        root.addView(info)

        setContentView(root)
    }
}
