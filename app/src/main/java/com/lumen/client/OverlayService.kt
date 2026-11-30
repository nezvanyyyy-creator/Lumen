package com.lumen.client

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import java.io.File
import kotlin.math.abs

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private lateinit var cfg: Config
    private var button: View? = null
    private var menu: View? = null

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startAsForeground()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val dir = externalMediaDirs.firstOrNull() ?: filesDir
        cfg = Config(File(dir, "config.json"))
        cfg.save() // создаём файл сразу, чтобы он был виден
        showButton()
    }

    override fun onDestroy() {
        button?.let { wm.removeView(it) }
        menu?.let { wm.removeView(it) }
        super.onDestroy()
    }

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("overlay", "Overlay", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "overlay")
            .setContentTitle("Lumen работает")
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .build()
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
    }

    private fun overlayParams(w: Int, h: Int) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT
    )

    // ---------- Плавающая кнопка ----------
    private fun showButton() {
        val size = dp(52)
        val b = TextView(this).apply {
            text = "L"; textSize = 20f; setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(Color.parseColor("#CC6C3CE0")) }
        }
        val lp = overlayParams(size, size).apply { gravity = Gravity.TOP or Gravity.START; x = dp(8); y = dp(120) }

        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var dx = 0f; var dy = 0f; var sx = 0; var sy = 0; var moved = false
        b.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dx = e.rawX; dy = e.rawY; sx = lp.x; sy = lp.y; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val mx = e.rawX - dx; val my = e.rawY - dy
                    if (abs(mx) > slop || abs(my) > slop) moved = true
                    if (moved) { lp.x = sx + mx.toInt(); lp.y = sy + my.toInt(); wm.updateViewLayout(b, lp) }
                }
                MotionEvent.ACTION_UP -> if (!moved) toggleMenu()
            }
            true
        }
        wm.addView(b, lp)
        button = b
    }

    // ---------- Меню ----------
    private fun toggleMenu() {
        if (menu != null) { cfg.save(); wm.removeView(menu); menu = null; return }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.argb(230, 24, 24, 32))
            }
        }
        panel.addView(TextView(this).apply {
            text = "Lumen"; textSize = 18f; setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(8))
        })

        val names = mapOf(
            "zoom" to "Зум", "freelook" to "Фрилук", "fps" to "FPS",
            "cps" to "CPS", "keystrokes" to "Кейстроки", "fullbright" to "Яркость (fullbright)"
        )
        for ((key, label) in names) {
            panel.addView(Switch(this).apply {
                text = label; setTextColor(Color.WHITE); textSize = 15f
                isChecked = cfg.modules[key] == true
                setPadding(0, dp(6), 0, dp(6))
                setOnCheckedChangeListener { _, c -> cfg.modules[key] = c; cfg.save() }
            })
        }

        val fovLabel = TextView(this).apply {
            setTextColor(Color.LTGRAY); text = "FOV при зуме: ${cfg.zoomFov}°"
            setPadding(0, dp(10), 0, 0)
        }
        panel.addView(fovLabel)
        panel.addView(SeekBar(this).apply {
            max = 70; progress = cfg.zoomFov - 10   // диапазон 10..80
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    cfg.zoomFov = p + 10
                    fovLabel.text = "FOV при зуме: ${cfg.zoomFov}°"
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) { cfg.save() }
            })
        })

        panel.addView(TextView(this).apply {
            text = "Закрыть"; setTextColor(Color.parseColor("#B79CFF")); textSize = 16f
            gravity = Gravity.CENTER; setPadding(0, dp(14), 0, dp(4))
            setOnClickListener { toggleMenu() }
        })

        val lp = overlayParams(dp(290), WindowManager.LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.CENTER }
        wm.addView(panel, lp)
        menu = panel
    }
}
