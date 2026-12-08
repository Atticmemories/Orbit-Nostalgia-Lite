package com.vagabound.player

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class VodPlayerHud(context: Context, private val titleText: String, private val actions: Actions) : FrameLayout(context) {
    interface Actions {
        fun togglePlayPause()
        fun back()
    }

    private val playButton: Button

    init {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xD9000000.toInt())
            setPadding(48, 48, 48, 48)
        }

        val titleTv = TextView(context).apply {
            text = titleText
            setTextColor(0xFFF4F4F5.toInt())
            textSize = 24f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(0, 0, 0, 16)
        }
        panel.addView(titleTv)

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        playButton = Button(context).apply {
            text = "Pause"
            setOnClickListener { actions.togglePlayPause() }
        }
        row.addView(playButton)

        val backBtn = Button(context).apply {
            text = "Back"
            setOnClickListener { actions.back() }
            setPadding(32, 0, 0, 0)
        }
        row.addView(backBtn)

        panel.addView(row)

        val lp = LayoutParams(-1, -2, Gravity.BOTTOM)
        addView(panel, lp)
    }

    fun updatePlayState(isPlaying: Boolean) {
        playButton.text = if (isPlaying) "Pause" else "Play"
    }
}
