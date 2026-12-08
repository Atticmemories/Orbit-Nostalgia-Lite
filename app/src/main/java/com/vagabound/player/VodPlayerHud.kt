package com.vagabound.player

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class VodPlayerHud @JvmOverloads constructor(
    context: Context,
    titleStr: String = "VOD Playback",
    private val actions: Actions? = null
) : FrameLayout(context) {
    interface Actions {
        fun togglePlayPause()
        fun back()
    }

    private val playPauseBtn: Button
    private val titleView: TextView
    private var isPlaying = true

    var listener: Listener? = null

    interface Listener {
        fun onPlayPauseClicked()
        fun onSeek(positionMs: Long)
        fun onAudioSelectClicked()
        fun onSubtitleSelectClicked()
    }

    init {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 52, 32, 28)
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x00000000, 0xD9000000.toInt(), 0xF5000000.toInt())
            )
        }
        val p = LayoutParams(-1, -2, Gravity.BOTTOM)
        addView(panel, p)

        titleView = TextView(context).apply {
            text = titleStr
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
        }
        panel.addView(titleView)

        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 16, 0, 0)
        }
        panel.addView(btnRow)

        playPauseBtn = Button(context).apply {
            text = "Pause"
            setOnClickListener {
                isPlaying = !isPlaying
                text = if (isPlaying) "Pause" else "Play"
                actions?.togglePlayPause()
                listener?.onPlayPauseClicked()
            }
        }
        btnRow.addView(playPauseBtn)

        val audioBtn = Button(context).apply {
            text = "Audio"
            setOnClickListener { listener?.onAudioSelectClicked() }
            setPadding(24, 0, 0, 0)
        }
        btnRow.addView(audioBtn)

        val subBtn = Button(context).apply {
            text = "Subtitles"
            setOnClickListener { listener?.onSubtitleSelectClicked() }
            setPadding(24, 0, 0, 0)
        }
        btnRow.addView(subBtn)

        val backBtn = Button(context).apply {
            text = "Back"
            setOnClickListener {
                actions?.back()
            }
            setPadding(24, 0, 0, 0)
        }
        btnRow.addView(backBtn)
    }

    fun updatePlayState(playing: Boolean) {
        isPlaying = playing
        playPauseBtn.text = if (playing) "Pause" else "Play"
    }

    fun setPlaying(playing: Boolean) {
        updatePlayState(playing)
    }

    fun setTitle(title: String) {
        titleView.text = title
    }

    fun setProgress(currentMs: Long, totalMs: Long) {
        // no-op or update if progress bar added
    }
}
