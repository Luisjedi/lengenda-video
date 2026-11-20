package br.fefe.legenda

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.widget.*

class MainActivity : Activity() {
    private lateinit var url: EditText
    private lateinit var out: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val prefs = getSharedPreferences("p", MODE_PRIVATE)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad * 2, pad, pad) }
        url = EditText(this).apply { hint = "URL do Worker (https://...)"; setText(prefs.getString("url", "")); setSingleLine() }
        val start = Button(this).apply { text = "Iniciar captura" }
        val stop = Button(this).apply { text = "Parar" }
        val copy = Button(this).apply { text = "Copiar texto" }
        out = TextView(this).apply { textSize = 16f; movementMethod = ScrollingMovementMethod() }
        root.addView(url); root.addView(start); root.addView(stop); root.addView(copy)
        root.addView(out, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        CaptureService.onText = { t -> runOnUiThread { out.append(t.trim() + "\n\n") } }

        start.setOnClickListener {
            prefs.edit().putString("url", url.text.toString().trim()).apply()
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        stop.setOnClickListener { startService(Intent(this, CaptureService::class.java).setAction("STOP")) }
        copy.setOnClickListener {
            val cm = getSystemService(android.content.ClipboardManager::class.java)
            cm.setPrimaryClip(android.content.ClipData.newPlainText("texto", out.text))
            Toast.makeText(this, "Copiado", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(c: Int, p: Array<out String>, r: IntArray) {
        val mpm = getSystemService(MediaProjectionManager::class.java)
        startActivityForResult(mpm.createScreenCaptureIntent(), 42)
    }

    @Deprecated("ok")
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        if (req == 42 && res == RESULT_OK && data != null) {
            val i = Intent(this, CaptureService::class.java)
                .putExtra("code", res).putExtra("data", data).putExtra("url", url.text.toString().trim())
            startForegroundService(i)
        }
    }
}
