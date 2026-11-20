package br.fefe.legenda

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.*
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.IBinder
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class CaptureService : Service() {
    companion object { var onText: ((String) -> Unit)? = null }
    @Volatile private var running = false
    private var rec: AudioRecord? = null
    private var mp: MediaProjection? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.action == "STOP") { stopAll(); return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("cap", "Captura", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "cap").setContentTitle("Legenda de Vídeo")
            .setContentText("Captando o áudio do celular").setSmallIcon(android.R.drawable.ic_btn_speak_now).build()
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)

        val url = i?.getStringExtra("url") ?: return START_NOT_STICKY
        val mpm = getSystemService(MediaProjectionManager::class.java)
        @Suppress("DEPRECATION")
        mp = mpm.getMediaProjection(i.getIntExtra("code", 0), i.getParcelableExtra("data")!!)

        val cfg = AudioPlaybackCaptureConfiguration.Builder(mp!!)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
            .addMatchingUsage(AudioAttributes.USAGE_GAME)
            .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN).build()
        val fmt = AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(16000).setChannelMask(AudioFormat.CHANNEL_IN_MONO).build()
        rec = AudioRecord.Builder().setAudioPlaybackCaptureConfig(cfg).setAudioFormat(fmt).setBufferSizeInBytes(65536).build()
        rec!!.startRecording()
        running = true

        Thread {
            val chunk = 16000 * 2 * 8 // 8 segundos
            val buf = ByteArray(8192)
            var acc = ByteArrayOutputStream()
            while (running) {
                val n2 = rec?.read(buf, 0, buf.size) ?: break
                if (n2 <= 0) continue
                acc.write(buf, 0, n2)
                if (acc.size() >= chunk) {
                    val pcm = acc.toByteArray(); acc = ByteArrayOutputStream()
                    if (!silent(pcm)) Thread { send(url, wav(pcm)) }.start()
                }
            }
        }.start()
        return START_NOT_STICKY
    }

    private fun silent(p: ByteArray): Boolean {
        val bb = ByteBuffer.wrap(p).order(ByteOrder.LITTLE_ENDIAN)
        var max = 0
        while (bb.remaining() >= 2) max = maxOf(max, abs(bb.short.toInt()))
        return max < 300
    }

    private fun wav(pcm: ByteArray): ByteArray {
        val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        h.put("RIFF".toByteArray()).putInt(36 + pcm.size).put("WAVEfmt ".toByteArray())
        h.putInt(16).putShort(1).putShort(1).putInt(16000).putInt(32000).putShort(2).putShort(16)
        h.put("data".toByteArray()).putInt(pcm.size)
        return h.array() + pcm
    }

    private fun send(url: String, body: ByteArray) {
        try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.doOutput = true
            c.setRequestProperty("Content-Type", "audio/wav")
            c.outputStream.use { it.write(body) }
            val txt = JSONObject(c.inputStream.bufferedReader().readText()).optString("text")
            if (txt.isNotBlank()) onText?.invoke(txt)
        } catch (e: Exception) { onText?.invoke("[erro: ${e.message}]") }
    }

    private fun stopAll() {
        running = false
        rec?.stop(); rec?.release(); rec = null
        mp?.stop(); mp = null
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
    }

    override fun onDestroy() { running = false; super.onDestroy() }
}
