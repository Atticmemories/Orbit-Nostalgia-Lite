package com.vagabound.player

import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout
import java.util.ArrayList

class VodPlayerActivity : AppCompatActivity(), VodPlayerHud.Actions {

    private var libVLC: LibVLC? = null
    private var mediaPlayer: MediaPlayer? = null
    private var videoLayout: VLCVideoLayout? = null
    private var hud: VodPlayerHud? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val streamUrl = intent.getStringExtra("stream_url") ?: run {
            finish()
            return
        }

        val root = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(-1, -1)
            setBackgroundColor(Color.BLACK)
        }

        videoLayout = VLCVideoLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        root.addView(videoLayout)

        hud = VodPlayerHud(this, "Jellyfin VOD", this).apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        root.addView(hud)

        setContentView(root)

        try {
            val options = ArrayList<String>().apply {
                add("--no-drop-late-frames")
                add("--no-skip-frames")
                add("--swscale-upscale")
                add("--audio-desync=0")
            }
            libVLC = LibVLC(this, options)
            mediaPlayer = MediaPlayer(libVLC).apply {
                attachViews(videoLayout!!, null, true, false)
                val media = Media(libVLC, Uri.parse(streamUrl))
                media.addOption(":audio-filter=normvol")
                setMedia(media)
                media.release()
                play()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun togglePlayPause() {
        mediaPlayer?.let {
            if (it.isPlaying) {
                it.pause()
                hud?.updatePlayState(false)
            } else {
                it.play()
                hud?.updatePlayState(true)
            }
        }
    }

    override fun back() {
        finish()
    }

    override fun onStop() {
        super.onStop()
        try {
            mediaPlayer?.stop()
            mediaPlayer?.detachViews()
            mediaPlayer?.release()
            libVLC?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
