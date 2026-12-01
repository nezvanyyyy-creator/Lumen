package com.lumen.client

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Слоты для свапа: 1..9 = хотбар, 10..36 = основной инвентарь, 0 = вторая рука (offhand).
 */
class SwapDef(var id: Int, var name: String, var a: Int, var b: Int, var hotkey: Boolean)

/** Предмет с кулдауном: id вида "minecraft:ender_pearl" и время в секундах. */
class CooldownDef(var item: String, var seconds: Int)

class Track(val uri: String, val name: String)

/**
 * Конфиг лежит в Android/media/<package>/config.json — эту папку
 * могут читать другие приложения (в т.ч. процесс игры с нашей .so).
 *
 * modules   — включён ли модуль (true/false)
 * values    — все настройки модулей плоским списком: "zoom.fov", "theme.accent", ...
 * swaps / cooldowns / playlist — списки
 */
class Config(private val file: File) {
    val modules = linkedMapOf<String, Boolean>()
    val values = HashMap<String, Any>()
    val swaps = ArrayList<SwapDef>()
    val cooldowns = ArrayList<CooldownDef>()
    val playlist = ArrayList<Track>()

    init {
        for (d in Modules.all) if (d.toggle) modules[d.key] = false
        load()
    }

    fun int(k: String, d: Int): Int = (values[k] as? Number)?.toInt() ?: d
    fun bool(k: String, d: Boolean): Boolean = values[k] as? Boolean ?: d
    fun str(k: String, d: String): String = values[k] as? String ?: d
    fun put(k: String, v: Any) { values[k] = v }

    fun load() {
        try {
            if (!file.exists()) return
            val j = JSONObject(file.readText())

            val m = j.optJSONObject("modules")
            if (m != null) for (k in modules.keys.toList()) modules[k] = m.optBoolean(k, false)

            values.clear()
            val v = j.optJSONObject("values")
            if (v != null) {
                val ks = v.keys()
                while (ks.hasNext()) {
                    val k = ks.next()
                    values[k] = v.get(k)
                }
            }
            // старый формат (этап 1)
            if (!values.containsKey("zoom.fov") && j.has("zoomFov")) values["zoom.fov"] = j.optInt("zoomFov", 30)

            swaps.clear()
            val sa = j.optJSONArray("swaps")
            if (sa != null) for (i in 0 until sa.length()) {
                val o = sa.getJSONObject(i)
                swaps.add(SwapDef(o.optInt("id", i + 1), o.optString("name", "Swap"), o.optInt("a", 9), o.optInt("b", 0), o.optBoolean("hotkey", true)))
            }

            cooldowns.clear()
            val ca = j.optJSONArray("cooldowns")
            if (ca != null) for (i in 0 until ca.length()) {
                val o = ca.getJSONObject(i)
                cooldowns.add(CooldownDef(o.optString("item", "minecraft:ender_pearl"), o.optInt("seconds", 15)))
            }

            playlist.clear()
            val pa = j.optJSONArray("playlist")
            if (pa != null) for (i in 0 until pa.length()) {
                val o = pa.getJSONObject(i)
                playlist.add(Track(o.optString("uri", ""), o.optString("name", "Track")))
            }
        } catch (_: Exception) { }
    }

    fun save() {
        try {
            val m = JSONObject()
            modules.forEach { (k, v) -> m.put(k, v) }
            val vals = JSONObject()
            values.forEach { (k, v) -> vals.put(k, v) }

            val sa = JSONArray()
            for (s in swaps) sa.put(JSONObject().put("id", s.id).put("name", s.name).put("a", s.a).put("b", s.b).put("hotkey", s.hotkey))
            val ca = JSONArray()
            for (c in cooldowns) ca.put(JSONObject().put("item", c.item).put("seconds", c.seconds))
            val pa = JSONArray()
            for (t in playlist) pa.put(JSONObject().put("uri", t.uri).put("name", t.name))

            val j = JSONObject()
                .put("modules", m)
                .put("values", vals)
                .put("swaps", sa)
                .put("cooldowns", ca)
                .put("playlist", pa)
                .put("zoomFov", int("zoom.fov", 30))
                .put("menuOpacity", int("theme.opacity", 90))

            file.parentFile?.mkdirs()
            file.writeText(j.toString(2))
            file.setReadable(true, false)
        } catch (_: Exception) { }
    }
}
