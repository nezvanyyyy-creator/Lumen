package com.lumen.client

import android.graphics.Color

/** Цвета и вид меню. Хранится в config.json (ключи theme.*). */
object Theme {
    class Preset(val name: String, val accent: Int, val bg: Int)

    val presets = listOf(
        Preset("Violet", Color.parseColor("#7C4DFF"), Color.rgb(18, 18, 26)),
        Preset("Emerald", Color.parseColor("#22C55E"), Color.rgb(13, 22, 18)),
        Preset("Ocean", Color.parseColor("#3B82F6"), Color.rgb(12, 18, 30)),
        Preset("Sunset", Color.parseColor("#F97316"), Color.rgb(26, 18, 15)),
        Preset("Rose", Color.parseColor("#EC4899"), Color.rgb(27, 15, 22)),
        Preset("Mono", Color.parseColor("#E5E7EB"), Color.rgb(20, 20, 20))
    )

    val swatches = listOf(
        "#7C4DFF", "#3B82F6", "#06B6D4", "#22C55E", "#EAB308",
        "#F97316", "#EF4444", "#EC4899", "#E5E7EB"
    ).map { Color.parseColor(it) }

    var accent = Color.parseColor("#7C4DFF")
    var bg = Color.rgb(18, 18, 26)
    var opacity = 90      // 20..100
    var radius = 16       // dp
    var preset = "Violet"

    fun panelColor(): Int =
        Color.argb(opacity * 255 / 100, Color.red(bg), Color.green(bg), Color.blue(bg))

    fun alpha(c: Int, a: Int): Int = Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))

    /** Цвет текста поверх акцентного цвета (тёмный, если акцент светлый). */
    fun onAccent(c: Int = accent): Int {
        val lum = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0
        return if (lum > 0.65) Color.rgb(20, 20, 28) else Color.WHITE
    }

    fun load(cfg: Config) {
        accent = cfg.int("theme.accent", accent)
        bg = cfg.int("theme.bg", bg)
        opacity = cfg.int("theme.opacity", opacity).coerceIn(20, 100)
        radius = cfg.int("theme.radius", radius).coerceIn(0, 28)
        preset = cfg.str("theme.preset", preset)
    }

    fun save(cfg: Config) {
        cfg.put("theme.accent", accent)
        cfg.put("theme.bg", bg)
        cfg.put("theme.opacity", opacity)
        cfg.put("theme.radius", radius)
        cfg.put("theme.preset", preset)
    }

    fun applyPreset(name: String, cfg: Config) {
        val p = presets.firstOrNull { it.name == name } ?: return
        accent = p.accent
        bg = p.bg
        preset = p.name
        save(cfg)
    }

    fun setAccent(c: Int, cfg: Config) {
        accent = c
        preset = "Custom"
        save(cfg)
    }
}
