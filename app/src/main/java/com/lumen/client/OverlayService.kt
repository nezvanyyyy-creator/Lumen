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
import android.net.Uri
import android.os.IBinder
import android.text.TextUtils
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.TextView
import java.io.File
import kotlin.math.abs

class OverlayService : Service(), LumenMenu.Host {

    companion object {
        /** Нужен ActionActivity, чтобы передать выбранные треки / новое имя. Всё в одном процессе. */
        var instance: OverlayService? = null
    }

    private lateinit var wm: WindowManager
    private lateinit var cfg: Config
    private lateinit var player: MusicPlayer
    private var button: TextView? = null
    private var menuView: View? = null
    private var menu: LumenMenu? = null
    private val hotkeyViews = LinkedHashMap<String, View>()
    private var hkSig = ""

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onBind(i: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        startAsForeground()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val dir = externalMediaDirs.firstOrNull() ?: filesDir
        cfg = Config(File(dir, "config.json"))
        Theme.load(cfg)
        cfg.save() // создаём файл сразу, чтобы он был виден
        player = MusicPlayer(this, cfg)
        showButton()
        refreshHotkeys()
    }

    override fun onDestroy() {
        instance = null
        menu?.dispose()
        menu = null
        menuView?.let { try { wm.removeView(it) } catch (_: Exception) { } }
        menuView = null
        button?.let { try { wm.removeView(it) } catch (_: Exception) { } }
        button = null
        for (v in hotkeyViews.values) {
            try { wm.removeView(v) } catch (_: Exception) { }
        }
        hotkeyViews.clear()
        player.release()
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

    // ================= LumenMenu.Host =================
    override fun changed() {
        cfg.save()
        updateButtonStyle()
        refreshHotkeys()
    }

    override fun close() = closeMenu()

    override fun pickMusic() {
        startActivity(
            Intent(this, ActionActivity::class.java)
                .putExtra("action", "music")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    override fun rename(kind: String, id: Int, current: String) {
        startActivity(
            Intent(this, ActionActivity::class.java)
                .putExtra("action", "rename")
                .putExtra("kind", kind)
                .putExtra("id", id)
                .putExtra("text", current)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    // вызывается из ActionActivity
    fun addTrack(uri: Uri, name: String) {
        val s = uri.toString()
        if (cfg.playlist.none { it.uri == s }) cfg.playlist.add(Track(s, name))
        cfg.save()
        menu?.onExternalChange()
    }

    fun onRenamed(kind: String, id: Int, text: String) {
        if (kind == "swap") {
            val sw = cfg.swaps.firstOrNull { it.id == id }
            if (sw != null) sw.name = text.ifBlank { "Swap $id" }
        }
        changed()
        menu?.onExternalChange()
    }

    // ================= Плавающая кнопка =================
    private fun updateButtonStyle() {
        val b = button ?: return
        b.background = circleBg(Theme.alpha(Theme.accent, 225), Color.argb(90, 255, 255, 255), dp(1))
        b.setTextColor(Theme.onAccent())
    }

    private fun showButton() {
        val size = dp(52)
        val b = TextView(this)
        b.text = "L"
        b.textSize = 20f
        b.gravity = Gravity.CENTER
        b.typeface = android.graphics.Typeface.DEFAULT_BOLD
        button = b
        updateButtonStyle()

        val lp = overlayParams(size, size)
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = dp(8)
        lp.y = dp(120)

        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var dx = 0f; var dy = 0f; var sx = 0; var sy = 0; var moved = false
        b.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dx = e.rawX; dy = e.rawY; sx = lp.x; sy = lp.y; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val mx = e.rawX - dx
                    val my = e.rawY - dy
                    if (abs(mx) > slop || abs(my) > slop) moved = true
                    if (moved) { lp.x = sx + mx.toInt(); lp.y = sy + my.toInt(); wm.updateViewLayout(b, lp) }
                }
                MotionEvent.ACTION_UP -> if (!moved) toggleMenu()
            }
            true
        }
        wm.addView(b, lp)
    }

    // ================= Меню =================
    private fun toggleMenu() {
        if (menuView != null) closeMenu() else openMenu()
    }

    private fun openMenu() {
        val dm = DisplayMetrics()
        wm.defaultDisplay.getRealMetrics(dm)
        val w = minOf((dm.widthPixels * 0.86f).toInt(), dp(780))
        val h = minOf((dm.heightPixels * 0.88f).toInt(), dp(420))
        val m = LumenMenu(this, cfg, player, this, w)
        val v = m.root
        val lp = overlayParams(w, h)
        lp.gravity = Gravity.CENTER
        wm.addView(v, lp)
        menu = m
        menuView = v
        v.alpha = 0f
        v.scaleX = 0.92f
        v.scaleY = 0.92f
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).start()
    }

    private fun closeMenu() {
        val v = menuView ?: return
        menuView = null
        menu?.dispose()
        menu = null
        cfg.save()
        v.animate().alpha(0f).scaleX(0.94f).scaleY(0.94f).setDuration(140).withEndAction {
            try { wm.removeView(v) } catch (_: Exception) { }
        }.start()
    }

    // ================= Экранные кнопки (хоткеи) =================
    private fun refreshHotkeys() {
        val wanted = ArrayList<Pair<String, String>>()
        if (cfg.modules["zoom"] == true && cfg.bool("zoom.hotkey", true)) wanted.add("zoom" to "Zoom")
        if (cfg.modules["freelook"] == true && cfg.bool("freelook.hotkey", true)) wanted.add("freelook" to "Free\nlook")
        if (cfg.modules["autopearl"] == true && cfg.bool("autopearl.hotkey", true)) wanted.add("autopearl" to "Pearl")
        if (cfg.modules["swap"] == true) {
            for (s in cfg.swaps) if (s.hotkey) wanted.add("swap${s.id}" to s.name)
        }

        val sig = wanted.joinToString("|") { it.first + ":" + it.second } +
            cfg.str("hk.shape", "Circle") + cfg.int("hk.size", 52) +
            cfg.int("hk.color", Modules.defaultHkColor) + cfg.int("hk.alpha", 80)
        if (sig == hkSig) return
        hkSig = sig

        for (v in hotkeyViews.values) {
            try { wm.removeView(v) } catch (_: Exception) { }
        }
        hotkeyViews.clear()
        for ((i, p) in wanted.withIndex()) addHotkey(p.first, p.second, i)
    }

    private fun addHotkey(id: String, label: String, index: Int) {
        val size = dp(cfg.int("hk.size", 52))
        val shapeName = cfg.str("hk.shape", "Circle")
        val color = cfg.int("hk.color", Modules.defaultHkColor)
        val alpha = cfg.int("hk.alpha", 80) * 255 / 100

        fun bg(pressed: Boolean): GradientDrawable {
            val g = GradientDrawable()
            if (shapeName == "Circle") {
                g.setShape(GradientDrawable.OVAL)
            } else {
                g.setShape(GradientDrawable.RECTANGLE)
                g.cornerRadius = if (shapeName == "Rounded") size * 0.3f else dp(3).toFloat()
            }
            g.setColor(Color.argb(if (pressed) 255 else alpha, Color.red(color), Color.green(color), Color.blue(color)))
            g.setStroke(dp(1), Color.argb(120, 255, 255, 255))
            return g
        }

        val b = TextView(this)
        b.text = label
        b.textSize = 10f
        b.gravity = Gravity.CENTER
        b.maxLines = 2
        b.ellipsize = TextUtils.TruncateAt.END
        b.setPadding(dp(4), 0, dp(4), 0)
        b.setTextColor(Theme.onAccent(color))
        b.background = bg(false)

        val params = overlayParams(size, size)
        params.gravity = Gravity.TOP or Gravity.START
        params.x = cfg.int("hk.$id.x", dp(80) + index * (size + dp(8)))
        params.y = cfg.int("hk.$id.y", dp(200))

        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var moved = false
        b.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY; startX = params.x; startY = params.y
                    moved = false
                    b.background = bg(true)
                    onHotkey(id, true)
                }
                MotionEvent.ACTION_MOVE -> {
                    val mx = e.rawX - downX
                    val my = e.rawY - downY
                    if (!moved && (abs(mx) > slop || abs(my) > slop)) { moved = true; onHotkey(id, false) }
                    if (moved) {
                        params.x = startX + mx.toInt()
                        params.y = startY + my.toInt()
                        wm.updateViewLayout(b, params)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    b.background = bg(false)
                    if (moved) {
                        cfg.put("hk.$id.x", params.x)
                        cfg.put("hk.$id.y", params.y)
                        cfg.save()
                    } else {
                        onHotkey(id, false)
                    }
                }
            }
            true
        }
        wm.addView(b, params)
        hotkeyViews[id] = b
    }

    /** Нажатие/отпускание экранной кнопки. Пока только лог: нативного модуля в игре ещё нет. */
    private fun onHotkey(id: String, down: Boolean) {
        Log.d("Lumen", "hotkey $id down=$down")
        // TODO (этап 2+): отправить команду нативному модулю через локальный сокет
    }
}
