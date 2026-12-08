package com.vagabound.player

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.SurfaceView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.interfaces.IVLCVout

class VodPlayerActivity : AppCompatActivity(), IVLCVout.Callback, VodPlayerHud.Listener {
    private var libVLC: LibVLC? = null
    private var mediaPlayer: MediaPlayer? = null
    private lateinit var surfaceView: SurfaceView
    private lateinit var hud: VodPlayerHud
    private var isPlaying = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra("stream_url") ?: ""
        val titleStr = intent.getStringExtra("title") ?: "VOD Playback"

        val root = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(-1, -1)
            setBackgroundColor(Color.BLACK)
        }

        surfaceView = SurfaceView(this).apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1, Gravity.CENTER)
        }
        root.addView(surfaceView)

        hud = VodPlayerHud(this, titleStr, object : VodPlayerHud.Actions {
            override fun togglePlayPause() {
                this@VodPlayerActivity.togglePlayPause()
            }
            override fun back() {
                finish()
            }
        }).apply {
            listener = this@VodPlayerActivity
        }
        root.addView(hud, FrameLayout.LayoutParams(-1, -1, Gravity.BOTTOM))

        setContentView(root)

        val options = ArrayList<String>().apply {
            add("--aout=opensles")
            add("--audio-time-stretch")
            add("-v")
            // 5.1 -> 2.0 stereo downmix configuration
            add(":audio-filter=normvol")
            add(":stereo-mode=0")
        }
        libVLC = LibVLC(this, options)
        mediaPlayer = MediaPlayer(libVLC).apply {
            vlcVout.setVideoView(surfaceView)
            vlcVout.addCallback(this@VodPlayerActivity)
            vlcVout.attachViews()

            if (url.isNotEmpty()) {
                val media = Media(libVLC, Uri.parse(url))
                media.addOption(":network-caching=1500")
                // Enable libass for ASS/SSA and native bitmap decoders for PGS/VobSub
                media.addOption(":freetype-rel-fontsize=16")
                setMedia(media)
                media.release()
                play()
            }
        }
    }

    private fun togglePlayPause() {
        mediaPlayer?.let {
            if (it.isPlaying) {
                it.pause()
                isPlaying = false
            } else {
                it.play()
                isPlaying = true
            }
            hud.updatePlayState(isPlaying)
        }
    }

    override fun onStop() {
        super.onStop()
        mediaPlayer?.let {
            it.stop()
            it.vlcVout.detachViews()
            it.release()
        }
        libVLC?.release()
    }

    override fun onSurfacesCreated(vlcVout: IVLCVout?) {}
    override fun onSurfacesDestroyed(vlcVout: IVLCVout?) {}

    override fun onPlayPauseClicked() {
        togglePlayPause()
    }

    override fun onSeek(positionMs: Long) {
        mediaPlayer?.time = positionMs
    }

    override fun onAudioSelectClicked() {
        mediaPlayer?.let { player ->
            val tracks = player.audioTracks
            if (tracks == null || tracks.isEmpty()) return
            val names = tracks.map { it.name }.toTypedArray()
            val checked = tracks.indexOfFirst { it.id == player.audioTrack }
            AlertDialog.Builder(this)
                .setTitle("Select Audio Track")
                .setSingleChoiceItems(names, checked) { dialog, which ->
                    player.audioTrack = tracks[which].id
                    dialog.dismiss()
                }
                .show()
        }
    }

    override fun onSubtitleSelectClicked() {
        mediaPlayer?.let { player ->
            val tracks = player.computeSpuTracks()
            if (tracks == null || tracks.isEmpty()) return
            val names = tracks.map { it.name }.toTypedArray()
            val checked = tracks.indexOfFirst { it.id == player.spuTrack }
            AlertDialog.Builder(this)
                .setTitle("Select Subtitle Track (libass / PGS)")
                .setSingleChoiceItems(names, checked) { dialog, which ->
                    player.spuTrack = tracks[which].id
                    dialog.dismiss()
                }
                .show()
        }
    }

    private fun MediaPlayer.computeSpuTracks(): Array<MediaPlayer.TrackDescription>? {
        return this.spuTracks
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                togglePlayPause()
                return true
            }
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                mediaPlayer?.let { it.time = it.time + 10000 }
                return true
            }
            KeyEvent.KEYCODE_MEDIA_REWIND -> {
                mediaPlayer?.let { it.time = maxOf(0L, it.time - 10000) }
                return true
            }
            KeyEvent.KEYCODE_BACK -> {
                finish()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }
}
