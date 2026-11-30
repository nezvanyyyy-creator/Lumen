package com.lumen.client

import org.json.JSONObject
import java.io.File

/**
 * Конфиг лежит в Android/media/<package>/config.json — эту папку
 * могут читать другие приложения (в т.ч. процесс игры с нашей .so).
 */
class Config(private val file: File) {
    val modules = linkedMapOf(
        "zoom" to false,
        "freelook" to false,
        "fps" to false,
        "cps" to false,
        "keystrokes" to false,
        "fullbright" to false
    )
    var zoomFov = 30      // FOV при зуме, градусы
    var menuOpacity = 90

    init { load() }

    fun load() {
        try {
            if (!file.exists()) return
            val j = JSONObject(file.readText())
            val m = j.optJSONObject("modules")
            if (m != null) for (k in modules.keys.toList()) modules[k] = m.optBoolean(k, false)
            zoomFov = j.optInt("zoomFov", 30)
            menuOpacity = j.optInt("menuOpacity", 90)
        } catch (_: Exception) { }
    }

    fun save() {
        try {
            val m = JSONObject()
            modules.forEach { (k, v) -> m.put(k, v) }
            val j = JSONObject().put("modules", m).put("zoomFov", zoomFov).put("menuOpacity", menuOpacity)
            file.parentFile?.mkdirs()
            file.writeText(j.toString(2))
            file.setReadable(true, false)
        } catch (_: Exception) { }
    }
}
