package com.vagabound.jellyfin

import android.os.Handler
import android.os.Looper
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException

class SessionManager(private val serverBase: String, private val accessToken: String, private val deviceId: String) {
    private val client = OkHttpClient()
    private val handler = Handler(Looper.getMainLooper())
    private var isPlaying = false
    private var currentItemId: String? = null
    private var positionTicks: Long = 0

    private val heartbeatRunnable = object : Runnable {
        override fun run() {
            if (isPlaying && currentItemId != null) {
                sendProgress()
                handler.postDelayed(this, 9000)
            }
        }
    }

    fun startSession(itemId: String, startPositionTicks: Long) {
        currentItemId = itemId
        positionTicks = startPositionTicks
        isPlaying = true
        sendStart()
        handler.removeCallbacks(heartbeatRunnable)
        handler.postDelayed(heartbeatRunnable, 9000)
    }

    fun updatePosition(ticks: Long) {
        positionTicks = ticks
    }

    fun stopSession() {
        if (!isPlaying) return
        isPlaying = false
        handler.removeCallbacks(heartbeatRunnable)
        sendStop()
    }

    private fun sendStart() {
        val url = "$serverBase/Sessions/Playing"
        val json = JSONObject().apply {
            put("ItemId", currentItemId)
            put("PositionTicks", positionTicks)
            put("IsPaused", false)
            put("IsMuted", false)
        }
        post(url, json)
    }

    private fun sendProgress() {
        val url = "$serverBase/Sessions/Playing/Progress"
        val json = JSONObject().apply {
            put("ItemId", currentItemId)
            put("PositionTicks", positionTicks)
            put("IsPaused", false)
        }
        post(url, json)
    }

    private fun sendStop() {
        val url = "$serverBase/Sessions/Playing/Stopped"
        val json = JSONObject().apply {
            put("ItemId", currentItemId)
            put("PositionTicks", positionTicks)
        }
        post(url, json)
    }

    private fun post(url: String, json: JSONObject) {
        val body = json.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val req = Request.Builder()
            .url(url)
            .header("X-Emby-Token", accessToken)
            .header("Authorization", "MediaBrowser Client=\"VagaboundTV\", Device=\"AndroidTV\", DeviceId=\"$deviceId\", Version=\"1.0.0\"")
            .post(body)
            .build()
        client.newCall(req).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {}
            override fun onResponse(call: Call, response: Response) {
                response.close()
            }
        })
    }
}
