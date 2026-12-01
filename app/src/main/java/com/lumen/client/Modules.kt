package com.lumen.client

import android.graphics.Color

// ---------- Типы настроек ----------
sealed class Opt(val key: String, val label: String)
class OToggle(key: String, label: String, val def: Boolean) : Opt(key, label)
class OSlider(key: String, label: String, val min: Int, val max: Int, val def: Int, val suffix: String = "") : Opt(key, label)
class OChoice(key: String, label: String, val options: List<String>, val def: String) : Opt(key, label)
class OColor(key: String, label: String, val def: Int) : Opt(key, label)

/**
 * toggle = есть ли переключатель вкл/выкл
 * custom = особая страница настроек ("swap", "cooldown", "music")
 */
class ModuleDef(
    val key: String,
    val tab: String,
    val title: String,
    val desc: String,
    val toggle: Boolean,
    val opts: List<Opt> = emptyList(),
    val custom: String? = null
)

object Modules {
    val tabs = listOf("Visuals", "Display", "Helper", "Theme")

    val cooldownItems = listOf(
        "minecraft:enchanted_golden_apple" to "Enchanted Golden Apple",
        "minecraft:golden_apple" to "Golden Apple",
        "minecraft:ender_pearl" to "Ender Pearl",
        "minecraft:chorus_fruit" to "Chorus Fruit",
        "minecraft:totem_of_undying" to "Totem of Undying",
        "minecraft:wind_charge" to "Wind Charge",
        "minecraft:shield" to "Shield",
        "minecraft:trident" to "Trident"
    )

    fun itemName(id: String): String = cooldownItems.firstOrNull { it.first == id }?.second ?: id

    val defaultHkColor: Int = Color.parseColor("#7C4DFF")
    private val white: Int = Color.WHITE
    private val positions = listOf("Top Left", "Top Right", "Bottom Left", "Bottom Right")

    val all: List<ModuleDef> = listOf(
        // ===== Visuals =====
        ModuleDef("zoom", "Visuals", "Zoom", "Приближение камеры по нажатию кнопки", true, listOf(
            OSlider("zoom.fov", "FOV при зуме", 10, 80, 30, "°"),
            OToggle("zoom.smooth", "Плавный зум", true),
            OSlider("zoom.speed", "Скорость зума", 1, 10, 5),
            OToggle("zoom.hotkey", "Кнопка на экране", true)
        )),
        ModuleDef("freelook", "Visuals", "Freelook", "Осмотр по сторонам, не поворачивая персонажа", true, listOf(
            OSlider("freelook.sens", "Чувствительность", 1, 10, 5),
            OToggle("freelook.invert", "Инвертировать вертикаль", false),
            OToggle("freelook.hotkey", "Кнопка на экране", true)
        )),
        ModuleDef("fullbright", "Visuals", "Fullbright", "Максимальная яркость: в пещерах и ночью всё видно", true, listOf(
            OSlider("fullbright.level", "Уровень яркости", 1, 10, 10)
        )),
        ModuleDef("targetesp", "Visuals", "TargetESP", "Эффект на сущности, которую вы бьёте", true, listOf(
            OColor("targetesp.color", "Цвет", Color.parseColor("#EF4444")),
            OChoice("targetesp.style", "Стиль", listOf("Ring", "Box", "Glow", "Pulse"), "Ring"),
            OSlider("targetesp.speed", "Скорость", 1, 10, 5),
            OSlider("targetesp.size", "Размер", 50, 200, 100, "%"),
            OSlider("targetesp.alpha", "Прозрачность", 10, 100, 70, "%")
        )),

        // ===== Display =====
        ModuleDef("fps", "Display", "FPS", "Счётчик кадров в секунду на экране", true, listOf(
            OColor("fps.color", "Цвет текста", white),
            OToggle("fps.bg", "Фон под текстом", true),
            OSlider("fps.scale", "Размер", 50, 200, 100, "%")
        )),
        ModuleDef("cps", "Display", "CPS", "Счётчик кликов в секунду", true, listOf(
            OChoice("cps.mode", "Что считать", listOf("Left", "Right", "Both"), "Both"),
            OColor("cps.color", "Цвет текста", white),
            OToggle("cps.bg", "Фон под текстом", true),
            OSlider("cps.scale", "Размер", 50, 200, 100, "%")
        )),
        ModuleDef("keystrokes", "Display", "Keystrokes", "Показывает нажатые кнопки движения и прыжка", true, listOf(
            OChoice("keystrokes.layout", "Раскладка", listOf("WASD", "WASD + Space", "WASD + Mouse"), "WASD + Space"),
            OColor("keystrokes.color", "Цвет", white),
            OSlider("keystrokes.scale", "Размер", 50, 200, 100, "%")
        )),
        ModuleDef("targethud", "Display", "TargetHUD", "Ник и здоровье цели, которую вы бьёте", true, listOf(
            OToggle("targethud.hpbar", "Полоска здоровья", true),
            OColor("targethud.color", "Цвет", white),
            OSlider("targethud.scale", "Размер", 50, 200, 100, "%")
        )),
        ModuleDef("armorhud", "Display", "ArmorHUD", "Броня и предмет в руке прямо на экране", true, listOf(
            OChoice("armorhud.dir", "Направление", listOf("Vertical", "Horizontal"), "Vertical"),
            OToggle("armorhud.hand", "Предмет в руке", true),
            OToggle("armorhud.dur", "Прочность", true),
            OSlider("armorhud.scale", "Размер", 50, 200, 100, "%")
        )),

        // ===== Helper =====
        ModuleDef("hud", "Helper", "HUD Settings", "Масштаб и расположение элементов на экране", false, listOf(
            OSlider("hud.scale", "Общий масштаб HUD", 50, 200, 100, "%"),
            OChoice("hud.pos", "Расположение", positions, "Top Left")
        )),
        ModuleDef("hotkeys", "Helper", "Hotkeys", "Вид экранных кнопок: форма, размер, цвет", false, listOf(
            OChoice("hk.shape", "Форма", listOf("Circle", "Rounded", "Square"), "Circle"),
            OSlider("hk.size", "Размер", 36, 80, 52, " dp"),
            OColor("hk.color", "Цвет", defaultHkColor),
            OSlider("hk.alpha", "Прозрачность", 20, 100, 80, "%")
        )),
        ModuleDef("music", "Helper", "Music Player", "Плеер: музыка из памяти телефона, плейлист", false, emptyList(), "music"),
        ModuleDef("cooldown", "Helper", "Cooldown", "Таймер кулдауна предметов с анимацией", true, listOf(
            OSlider("cooldown.scale", "Размер", 50, 200, 100, "%"),
            OToggle("cooldown.anim", "Анимация таймера", true)
        ), "cooldown"),
        ModuleDef("swap", "Helper", "Swap", "Быстрая перестановка предметов между слотами", true, emptyList(), "swap"),
        ModuleDef("autopearl", "Helper", "AutoPearl", "Перл вылетает по кнопке, брать в руки не нужно", true, listOf(
            OToggle("autopearl.hotkey", "Кнопка на экране", true),
            OToggle("autopearl.back", "Вернуть предмет в руку", true)
        ))
    )
}
