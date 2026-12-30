package com.yeet.phonedesk

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.IBinder
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.concurrent.thread

class AudioService : Service() {
    private val secret = BuildConfig.AUDIO_SECRET
    @Volatile private var running = true
    @Volatile private var socket: Socket? = null
    private var projection: MediaProjection? = null

    override fun onBind(i: Intent?): IBinder? = null

    @Suppress("DEPRECATION")
    override fun onStartCommand(i: Intent, f: Int, id: Int): Int {
        val ch = "audio"
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(ch, "Audio stream", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, ch)
            .setContentTitle("Streaming phone audio to PC")
            .setSmallIcon(android.R.drawable.ic_media_play).build()
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)

        val host = i.getStringExtra("host")
        if (host.isNullOrBlank()) { stopSelf(); return START_NOT_STICKY }

        val mpm = getSystemService(MediaProjectionManager::class.java)
        val proj = mpm.getMediaProjection(i.getIntExtra("code", 0), i.getParcelableExtra("data")!!)
            ?: run { stopSelf(); return START_NOT_STICKY }
        proj.registerCallback(object : MediaProjection.Callback() {}, null) // required on Android 14+
        projection = proj
        thread { stream(proj, host) }
        return START_NOT_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun stream(proj: MediaProjection, host: String) {
        val cfg = AudioPlaybackCaptureConfiguration.Builder(proj)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
            .addMatchingUsage(AudioAttributes.USAGE_GAME)
            .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
            .build()
        val fmt = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(48000)
            .setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build()
        val minBuf = AudioRecord.getMinBufferSize(
            48000, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = AudioRecord.Builder()
            .setAudioFormat(fmt)
            .setAudioPlaybackCaptureConfig(cfg)
            .setBufferSizeInBytes(minBuf * 2).build()

        val buf = ByteArray(3840) // 20 ms of audio
        while (running) {
            val s = Socket()
            try {
                s.connect(InetSocketAddress(host, 5556), 3000)
                s.tcpNoDelay = true
                socket = s
                val out = s.getOutputStream()
                out.write("AUTH $secret\n".toByteArray())
                rec.startRecording()
                while (running) {
                    val n = rec.read(buf, 0, buf.size)
                    if (n <= 0) break
                    out.write(buf, 0, n)
                }
            } catch (_: Exception) {
            } finally {
                try { rec.stop() } catch (_: Exception) {}
                try { s.close() } catch (_: Exception) {}
            }
            if (running) {
                try { Thread.sleep(2000) } catch (_: InterruptedException) {}
            }
        }
        rec.release()
    }

    override fun onDestroy() {
        running = false
        try { socket?.close() } catch (_: Exception) {}
        projection?.stop()
        super.onDestroy()
    }
}