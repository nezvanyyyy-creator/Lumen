package com.lumen.client

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

/**
 * Главное меню: слева вкладки, справа карточки модулей / экран настроек.
 * Всё нарисовано кодом, без XML.
 */
class LumenMenu(
    private val ctx: Context,
    private val cfg: Config,
    private val player: MusicPlayer,
    private val host: Host,
    widthPx: Int
) {
    interface Host {
        fun changed()                       // сохранить конфиг и обновить экранные кнопки
        fun close()
        fun pickMusic()
        fun rename(kind: String, id: Int, current: String)
    }

    val root = LinearLayout(ctx)
    private val compact = widthPx < ctx.dp(560)
    private val panelBg = GradientDrawable()
    private val tabsBox = LinearLayout(ctx)
    private val titleView = TextView(ctx)
    private val backBtn = IconView(ctx, "back")
    private val content = FrameLayout(ctx)
    private var tab = 0
    private var openDef: ModuleDef? = null
    private var expandedSwap = -1
    private var pickingB = false

    private fun dp(v: Int) = ctx.dp(v)

    init {
        root.orientation = LinearLayout.HORIZONTAL
        root.background = panelBg
        applyPanelBg()

        // ----- левая колонка -----
        val left = LinearLayout(ctx)
        left.orientation = LinearLayout.VERTICAL
        left.setPadding(dp(10), dp(14), dp(10), dp(10))
        left.addView(TextView(ctx).apply {
            text = if (compact) "L" else "Lumen"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = if (compact) Gravity.CENTER else Gravity.START
            setPadding(dp(6), 0, dp(6), dp(12))
        }, lin(MATCH, WRAP))
        tabsBox.orientation = LinearLayout.VERTICAL
        left.addView(tabsBox, lin(MATCH, 0, 1f))
        left.addView(TextView(ctx).apply {
            text = "UI 0.2"
            textSize = 10f
            setTextColor(Color.argb(110, 255, 255, 255))
            gravity = Gravity.CENTER
        }, lin(MATCH, WRAP))
        root.addView(left, lin(dp(if (compact) 64 else 150), MATCH))

        val divider = View(ctx)
        divider.setBackgroundColor(Color.argb(30, 255, 255, 255))
        root.addView(divider, lin(dp(1), MATCH))

        // ----- правая часть -----
        val right = LinearLayout(ctx)
        right.orientation = LinearLayout.VERTICAL
        right.setPadding(dp(14), dp(10), dp(14), dp(10))

        val header = LinearLayout(ctx)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        backBtn.setPadding(dp(4), dp(4), dp(4), dp(4))
        backBtn.visibility = View.GONE
        backBtn.setOnClickListener { openDef = null; showTab(false) }
        header.addView(backBtn, lin(dp(32), dp(32)))
        titleView.textSize = 18f
        titleView.typeface = Typeface.DEFAULT_BOLD
        titleView.setTextColor(Color.WHITE)
        header.addView(titleView, lin(0, WRAP, 1f))
        val closeBtn = IconView(ctx, "close", Color.argb(220, 255, 255, 255))
        closeBtn.setPadding(dp(6), dp(6), dp(6), dp(6))
        closeBtn.setOnClickListener { host.close() }
        header.addView(closeBtn, lin(dp(32), dp(32)))
        right.addView(header, lin(MATCH, WRAP).apply { setMargins(0, 0, 0, dp(8)) })
        right.addView(content, lin(MATCH, 0, 1f))
        root.addView(right, lin(0, MATCH, 1f))

        player.onChange = {
            val d = openDef
            if (d != null && d.custom == "music") showSettings(d, false, true)
        }
        refresh()
    }

    // ================= публичные =================
    fun dispose() { player.onChange = null }

    fun refresh() {
        buildTabs()
        val d = openDef
        if (d != null) showSettings(d, false, true) else showTab(false, true)
    }

    fun onExternalChange() = rebuildSettings()

    // ================= общее =================
    private fun applyPanelBg() {
        panelBg.setColor(Theme.panelColor())
        panelBg.cornerRadius = dp(Theme.radius).toFloat()
        panelBg.setStroke(dp(1), Color.argb(40, 255, 255, 255))
    }

    private fun rebuildSettings() {
        val d = openDef
        if (d != null) showSettings(d, false, true)
    }

    private fun setHeader(title: String, back: Boolean) {
        titleView.text = title
        backBtn.visibility = if (back) View.VISIBLE else View.GONE
    }

    private fun swap(v: View, animate: Boolean, keep: Boolean) {
        val oldY = (content.getChildAt(0) as? ScrollView)?.scrollY ?: 0
        content.removeAllViews()
        content.addView(v, FrameLayout.LayoutParams(MATCH, MATCH))
        if (keep && v is ScrollView) v.post { v.scrollTo(0, oldY) }
        if (animate) {
            v.alpha = 0f
            v.translationY = dp(10).toFloat()
            v.animate().alpha(1f).translationY(0f).setDuration(180).start()
        }
    }

    private fun scroll(inner: View): ScrollView {
        val s = ScrollView(ctx)
        s.isVerticalScrollBarEnabled = false
        s.overScrollMode = View.OVER_SCROLL_NEVER
        s.addView(inner)
        return s
    }

    private fun gap() = lin(MATCH, WRAP).apply { setMargins(0, 0, 0, dp(14)) }

    // ================= вкладки =================
    private fun buildTabs() {
        tabsBox.removeAllViews()
        val icons = listOf("visuals", "display", "helper", "theme")
        for ((i, name) in Modules.tabs.withIndex()) {
            val sel = i == tab
            val fg = if (sel) Color.WHITE else Color.argb(190, 255, 255, 255)
            val row = LinearLayout(ctx)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = if (compact) Gravity.CENTER else Gravity.CENTER_VERTICAL
            row.setPadding(dp(10), dp(9), dp(10), dp(9))
            row.background = roundBg(if (sel) Theme.alpha(Theme.accent, 70) else Color.TRANSPARENT, dp(10).toFloat())
            row.setOnClickListener {
                tab = i
                openDef = null
                buildTabs()
                showTab()
            }
            row.addView(IconView(ctx, icons[i], if (sel) Theme.accent else fg), lin(dp(20), dp(20)))
            if (!compact) {
                row.addView(TextView(ctx).apply {
                    text = name
                    textSize = 14f
                    setTextColor(fg)
                    setPadding(dp(10), 0, 0, 0)
                }, lin(WRAP, WRAP))
            }
            tabsBox.addView(row, lin(MATCH, WRAP).apply { setMargins(0, 0, 0, dp(4)) })
        }
    }

    private fun showTab(animate: Boolean = true, keep: Boolean = false) {
        val name = Modules.tabs[tab]
        setHeader(name, false)
        swap(if (name == "Theme") themePage() else moduleList(name), animate, keep)
    }

    private fun showSettings(d: ModuleDef, animate: Boolean = true, keep: Boolean = false) {
        openDef = d
        setHeader(d.title, true)
        swap(settingsPage(d), animate, keep)
    }

    // ================= карточки модулей =================
    private fun moduleList(tabName: String): View {
        val defs = Modules.all.filter { it.tab == tabName }
        val cols = if (compact) 1 else 2
        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(0, 0, 0, dp(8))
        for (chunk in defs.chunked(cols)) {
            val row = LinearLayout(ctx)
            row.orientation = LinearLayout.HORIZONTAL
            for (d in chunk) {
                row.addView(card(d), lin(0, MATCH, 1f).apply { setMargins(dp(5), 0, dp(5), dp(10)) })
            }
            repeat(cols - chunk.size) { row.addView(View(ctx), lin(0, 1, 1f)) }
            col.addView(row, lin(MATCH, WRAP))
        }
        return scroll(col)
    }

    private fun styleCard(bg: GradientDrawable, on: Boolean, animate: Boolean) {
        val offFill = Color.argb(22, 255, 255, 255)
        val onFill = Theme.alpha(Theme.accent, 55)
        val offStroke = Color.argb(30, 255, 255, 255)
        val onStroke = Theme.accent
        fun setT(t: Float) {
            bg.setColor(mix(offFill, onFill, t))
            bg.setStroke(dp(1), mix(offStroke, onStroke, t))
        }
        val target = if (on) 1f else 0f
        if (!animate) { setT(target); return }
        ValueAnimator.ofFloat(1f - target, target).apply {
            duration = 200
            addUpdateListener { setT(it.animatedValue as Float) }
            start()
        }
    }

    private fun card(d: ModuleDef): View {
        val bg = GradientDrawable()
        bg.cornerRadius = dp(12).toFloat()
        val c = LinearLayout(ctx)
        c.orientation = LinearLayout.VERTICAL
        c.setPadding(dp(12), dp(10), dp(12), dp(10))
        c.background = bg

        val top = LinearLayout(ctx)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(TextView(ctx).apply {
            text = d.title
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }, lin(0, WRAP, 1f))

        val toggle: ToggleView? = if (d.toggle) {
            ToggleView(ctx, cfg.modules[d.key] == true) { on ->
                cfg.modules[d.key] = on
                styleCard(bg, on, true)
                host.changed()
            }
        } else null
        if (toggle != null) top.addView(toggle, lin(WRAP, WRAP))
        c.addView(top, lin(MATCH, WRAP))

        c.addView(TextView(ctx).apply {
            text = d.desc
            textSize = 11.5f
            setTextColor(Color.argb(170, 255, 255, 255))
            maxLines = 3
            ellipsize = TextUtils.TruncateAt.END
            setPadding(0, dp(4), 0, dp(8))
        }, lin(MATCH, WRAP))
        c.addView(View(ctx), lin(MATCH, 0, 1f))

        if (d.opts.isNotEmpty() || d.custom != null) {
            val chip = LinearLayout(ctx)
            chip.orientation = LinearLayout.HORIZONTAL
            chip.gravity = Gravity.CENTER_VERTICAL
            chip.setPadding(dp(8), dp(5), dp(10), dp(5))
            chip.background = roundBg(Color.argb(30, 255, 255, 255), dp(10).toFloat())
            chip.addView(IconView(ctx, "gear", Color.argb(230, 255, 255, 255)), lin(dp(16), dp(16)))
            chip.addView(TextView(ctx).apply {
                text = "Настройки"
                textSize = 12f
                setTextColor(Color.argb(230, 255, 255, 255))
                setPadding(dp(6), 0, 0, 0)
            }, lin(WRAP, WRAP))
            chip.setOnClickListener { showSettings(d) }
            c.addView(chip, lin(WRAP, WRAP))
        }

        styleCard(bg, toggle != null && cfg.modules[d.key] == true, false)
        c.setOnClickListener {
            if (toggle != null) toggle.performClick() else showSettings(d)
        }
        return c
    }

    // ================= экран настроек =================
    private fun settingsPage(d: ModuleDef): View {
        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(0, 0, 0, dp(8))
        for (o in d.opts) col.addView(optRow(o), gap())
        when (d.custom) {
            "swap" -> swapSection(col)
            "cooldown" -> cooldownSection(col)
            "music" -> musicSection(col)
        }
        return scroll(col)
    }

    private fun optRow(o: Opt): View = when (o) {
        is OToggle -> {
            val r = LinearLayout(ctx)
            r.orientation = LinearLayout.HORIZONTAL
            r.gravity = Gravity.CENTER_VERTICAL
            r.addView(lbl(o.label), lin(0, WRAP, 1f))
            r.addView(ToggleView(ctx, cfg.bool(o.key, o.def)) { on ->
                cfg.put(o.key, on)
                host.changed()
            }, lin(WRAP, WRAP))
            r
        }
        is OSlider -> sliderRow(o.label, o.min, o.max, cfg.int(o.key, o.def), o.suffix, { v -> cfg.put(o.key, v) }, { host.changed() })
        is OChoice -> labeled(o.label, chipsPlain(o.options, cfg.str(o.key, o.def)) { sel ->
            cfg.put(o.key, sel)
            host.changed()
        })
        is OColor -> labeled(o.label, swatches(cfg.int(o.key, o.def)) { col ->
            cfg.put(o.key, col)
            host.changed()
        })
    }

    // ================= вкладка Theme =================
    private fun hueOf(c: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(c, hsv)
        return hsv[0].toInt().coerceIn(0, 360)
    }

    private fun themePage(): View {
        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(0, 0, 0, dp(8))

        col.addView(labeled("Пресеты", chipsPlain(Theme.presets.map { it.name }, Theme.preset) { n ->
            Theme.applyPreset(n, cfg)
            host.changed()
            applyPanelBg()
            refresh()
        }), gap())

        col.addView(labeled("Акцентный цвет", swatches(Theme.accent) { c ->
            Theme.setAccent(c, cfg)
            host.changed()
            refresh()
        }), gap())

        var hue = hueOf(Theme.accent)
        col.addView(sliderRow("Оттенок", 0, 360, hue, "°", { v -> hue = v }, {
            Theme.setAccent(Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.75f, 1f)), cfg)
            host.changed()
            refresh()
        }), gap())

        col.addView(sliderRow("Прозрачность меню", 20, 100, Theme.opacity, "%", { v ->
            Theme.opacity = v
            applyPanelBg()
        }, { Theme.save(cfg); host.changed() }), gap())

        col.addView(sliderRow("Скругление углов", 0, 28, Theme.radius, "", { v ->
            Theme.radius = v
            applyPanelBg()
        }, { Theme.save(cfg); host.changed() }), gap())

        return scroll(col)
    }

    // ================= Swap =================
    private fun slotName(n: Int) = if (n == 0) "Offhand" else "Слот $n"

    private fun swapSection(col: LinearLayout) {
        col.addView(hint("Свап меняет два слота местами. Слоты 1–9 это хотбар, 10–36 инвентарь, Offhand это вторая рука (тотем)."), lin(MATCH, WRAP))
        col.addView(actionButton("Новый свап", "plus") {
            val id = (cfg.swaps.maxOfOrNull { it.id } ?: 0) + 1
            cfg.swaps.add(SwapDef(id, "Swap $id", 9, 0, true))
            expandedSwap = id
            pickingB = false
            host.changed()
            rebuildSettings()
        }, lin(WRAP, WRAP).apply { setMargins(0, 0, 0, dp(10)) })
        if (cfg.swaps.isEmpty()) col.addView(hint("Пока пусто."), lin(MATCH, WRAP))
        for (s in cfg.swaps) col.addView(swapCard(s), lin(MATCH, WRAP).apply { setMargins(0, 0, 0, dp(10)) })
    }

    private fun swapCard(s: SwapDef): View {
        val c = LinearLayout(ctx)
        c.orientation = LinearLayout.VERTICAL
        c.setPadding(dp(12), dp(10), dp(12), dp(10))
        c.background = roundBg(Color.argb(22, 255, 255, 255), dp(12).toFloat(), Color.argb(30, 255, 255, 255), dp(1))

        val top = LinearLayout(ctx)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(TextView(ctx).apply {
            text = s.name
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }, lin(0, WRAP, 1f))
        top.addView(smallBtn("Имя") { host.rename("swap", s.id, s.name) }, lin(WRAP, WRAP).apply { setMargins(0, 0, dp(8), 0) })
        top.addView(iconBtn("trash", Color.argb(30, 255, 255, 255), Color.rgb(255, 130, 130), dp(7)) {
            cfg.swaps.remove(s)
            host.changed()
            rebuildSettings()
        }, lin(dp(30), dp(30)))
        c.addView(top, lin(MATCH, WRAP))

        c.addView(TextView(ctx).apply {
            text = "${slotName(s.a)}  →  ${slotName(s.b)}"
            textSize = 13f
            setTextColor(Theme.accent)
            setPadding(0, dp(6), 0, dp(6))
        }, lin(MATCH, WRAP))

        val hk = LinearLayout(ctx)
        hk.orientation = LinearLayout.HORIZONTAL
        hk.gravity = Gravity.CENTER_VERTICAL
        hk.addView(lbl("Кнопка на экране"), lin(0, WRAP, 1f))
        hk.addView(ToggleView(ctx, s.hotkey) { on ->
            s.hotkey = on
            host.changed()
        }, lin(WRAP, WRAP))
        c.addView(hk, lin(MATCH, WRAP))

        if (expandedSwap == s.id) {
            c.addView(miniInventory(s), lin(MATCH, WRAP).apply { setMargins(0, dp(8), 0, 0) })
        } else {
            c.addView(smallBtn("Изменить слоты") {
                expandedSwap = s.id
                pickingB = false
                rebuildSettings()
            }, lin(WRAP, WRAP).apply { setMargins(0, dp(8), 0, 0) })
        }
        return c
    }

    private fun miniInventory(s: SwapDef): View {
        val box = LinearLayout(ctx)
        box.orientation = LinearLayout.VERTICAL

        val pick = LinearLayout(ctx)
        pick.orientation = LinearLayout.HORIZONTAL
        pick.addView(pickChip("Откуда: ${slotName(s.a)}", !pickingB) {
            pickingB = false
            rebuildSettings()
        }, lin(WRAP, WRAP).apply { setMargins(0, 0, dp(8), 0) })
        pick.addView(pickChip("Куда: ${slotName(s.b)}", pickingB) {
            pickingB = true
            rebuildSettings()
        }, lin(WRAP, WRAP))
        box.addView(pick, lin(MATCH, WRAP).apply { setMargins(0, 0, 0, dp(8)) })

        val green = Color.rgb(34, 197, 94)
        fun cell(n: Int): View {
            val t = TextView(ctx)
            t.text = if (n == 0) "OH" else n.toString()
            t.textSize = 11f
            t.gravity = Gravity.CENTER
            val isA = s.a == n
            val isB = s.b == n
            t.setTextColor(if (isA) Theme.onAccent() else if (isB) Color.rgb(10, 30, 15) else Color.argb(220, 255, 255, 255))
            t.background = roundBg(
                if (isA) Theme.accent else if (isB) green else Color.argb(28, 255, 255, 255),
                dp(6).toFloat()
            )
            t.setOnClickListener {
                if (!pickingB) { s.a = n; pickingB = true } else { s.b = n; pickingB = false }
                host.changed()
                rebuildSettings()
            }
            return t
        }

        for (r in 0 until 4) {
            val rowL = LinearLayout(ctx)
            rowL.orientation = LinearLayout.HORIZONTAL
            val range = if (r < 3) (10 + r * 9)..(18 + r * 9) else 1..9
            for (n in range) {
                rowL.addView(cell(n), lin(dp(30), dp(30)).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
            }
            box.addView(rowL, lin(WRAP, WRAP).apply { if (r == 3) setMargins(0, dp(6), 0, 0) })
        }

        val oh = LinearLayout(ctx)
        oh.orientation = LinearLayout.HORIZONTAL
        oh.gravity = Gravity.CENTER_VERTICAL
        oh.addView(cell(0), lin(dp(30), dp(30)).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
        oh.addView(TextView(ctx).apply {
            text = "Offhand (вторая рука)"
            textSize = 12f
            setTextColor(Color.argb(170, 255, 255, 255))
            setPadding(dp(6), 0, 0, 0)
        }, lin(WRAP, WRAP))
        box.addView(oh, lin(WRAP, WRAP).apply { setMargins(0, dp(6), 0, dp(6)) })

        box.addView(smallBtn("Свернуть") { expandedSwap = -1; rebuildSettings() }, lin(WRAP, WRAP))
        return box
    }

    private fun pickChip(title: String, active: Boolean, onClick: () -> Unit): View {
        val t = TextView(ctx)
        t.text = title
        t.textSize = 12.5f
        t.setPadding(dp(12), dp(6), dp(12), dp(6))
        t.setTextColor(if (active) Theme.onAccent() else Color.argb(220, 255, 255, 255))
        t.background = roundBg(if (active) Theme.accent else Color.argb(34, 255, 255, 255), dp(10).toFloat())
        t.setOnClickListener { onClick() }
        return t
    }

    // ================= Cooldown =================
    private fun cooldownSection(col: LinearLayout) {
        col.addView(sectionTitle("Предметы с кулдауном"), lin(MATCH, WRAP))
        col.addView(hint("Игра не отдаёт серверный кулдаун, поэтому время задаёшь сам. Таймер стартует при использовании предмета. Текстуры предметов подключим позже, из установленной игры."), lin(MATCH, WRAP))
        col.addView(actionButton("Добавить предмет", "plus") {
            val used = cfg.cooldowns.map { it.item }.toSet()
            val next = Modules.cooldownItems.firstOrNull { it.first !in used }?.first ?: Modules.cooldownItems[0].first
            cfg.cooldowns.add(CooldownDef(next, 15))
            host.changed()
            rebuildSettings()
        }, lin(WRAP, WRAP).apply { setMargins(0, 0, 0, dp(10)) })
        if (cfg.cooldowns.isEmpty()) col.addView(hint("Пока пусто."), lin(MATCH, WRAP))
        for (cd in cfg.cooldowns) col.addView(cooldownCard(cd), lin(MATCH, WRAP).apply { setMargins(0, 0, 0, dp(10)) })
    }

    private fun cooldownCard(cd: CooldownDef): View {
        val c = LinearLayout(ctx)
        c.orientation = LinearLayout.VERTICAL
        c.setPadding(dp(12), dp(10), dp(12), dp(10))
        c.background = roundBg(Color.argb(22, 255, 255, 255), dp(12).toFloat(), Color.argb(30, 255, 255, 255), dp(1))

        val top = LinearLayout(ctx)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        val ph = TextView(ctx)
        ph.text = Modules.itemName(cd.item).take(1)
        ph.gravity = Gravity.CENTER
        ph.textSize = 14f
        ph.typeface = Typeface.DEFAULT_BOLD
        ph.setTextColor(Theme.accent)
        ph.background = roundBg(Theme.alpha(Theme.accent, 50), dp(8).toFloat())
        top.addView(ph, lin(dp(32), dp(32)).apply { setMargins(0, 0, dp(10), 0) })
        top.addView(TextView(ctx).apply {
            text = Modules.itemName(cd.item)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
        }, lin(0, WRAP, 1f))
        top.addView(iconBtn("trash", Color.argb(30, 255, 255, 255), Color.rgb(255, 130, 130), dp(7)) {
            cfg.cooldowns.remove(cd)
            host.changed()
            rebuildSettings()
        }, lin(dp(30), dp(30)))
        c.addView(top, lin(MATCH, WRAP))

        c.addView(chips(Modules.cooldownItems.map { it.first }, cd.item, { id -> Modules.itemName(id) }) { id ->
            cd.item = id
            host.changed()
            rebuildSettings()
        }, lin(MATCH, WRAP).apply { setMargins(0, dp(10), 0, dp(10)) })

        val valueTv = TextView(ctx)
        valueTv.text = "${cd.seconds} с"
        valueTv.textSize = 14f
        valueTv.typeface = Typeface.DEFAULT_BOLD
        valueTv.setTextColor(Theme.accent)
        valueTv.gravity = Gravity.CENTER
        valueTv.minWidth = dp(54)

        fun step(label: String, delta: Int): View = smallBtn(label) {
            cd.seconds = (cd.seconds + delta).coerceIn(1, 600)
            valueTv.text = "${cd.seconds} с"
            host.changed()
        }

        val st = LinearLayout(ctx)
        st.orientation = LinearLayout.HORIZONTAL
        st.gravity = Gravity.CENTER_VERTICAL
        st.addView(lbl("Время"), lin(0, WRAP, 1f))
        st.addView(step("−10", -10), lin(WRAP, WRAP).apply { setMargins(0, 0, dp(4), 0) })
        st.addView(step("−1", -1), lin(WRAP, WRAP))
        st.addView(valueTv, lin(WRAP, WRAP))
        st.addView(step("+1", 1), lin(WRAP, WRAP).apply { setMargins(0, 0, dp(4), 0) })
        st.addView(step("+10", 10), lin(WRAP, WRAP))
        c.addView(st, lin(MATCH, WRAP))
        return c
    }

    // ================= Music Player =================
    private fun musicSection(col: LinearLayout) {
        val cur = cfg.playlist.getOrNull(player.index)
        col.addView(TextView(ctx).apply {
            text = cur?.name ?: "Плейлист пуст"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER
        }, lin(MATCH, WRAP).apply { setMargins(0, dp(4), 0, dp(10)) })

        val ctl = LinearLayout(ctx)
        ctl.orientation = LinearLayout.HORIZONTAL
        ctl.gravity = Gravity.CENTER
        ctl.addView(iconBtn("prev", Color.argb(34, 255, 255, 255), Color.WHITE, dp(10)) { player.prev() }, lin(dp(42), dp(42)).apply { setMargins(dp(8), 0, dp(8), 0) })
        ctl.addView(
            iconBtn(if (player.playing) "pause" else "play", Theme.accent, Theme.onAccent(), dp(12)) { player.toggle() },
            lin(dp(52), dp(52)).apply { setMargins(dp(8), 0, dp(8), 0) }
        )
        ctl.addView(iconBtn("next", Color.argb(34, 255, 255, 255), Color.WHITE, dp(10)) { player.next() }, lin(dp(42), dp(42)).apply { setMargins(dp(8), 0, dp(8), 0) })
        col.addView(ctl, lin(MATCH, WRAP).apply { setMargins(0, 0, 0, dp(14)) })

        col.addView(sliderRow("Громкость", 0, 100, cfg.int("music.volume", 80), "%", { v ->
            cfg.put("music.volume", v)
            player.setVolume(v)
        }, { host.changed() }), gap())

        col.addView(sectionTitle("Плейлист"), lin(MATCH, WRAP))
        col.addView(actionButton("Добавить треки", "plus") { host.pickMusic() }, lin(WRAP, WRAP).apply { setMargins(0, 0, 0, dp(10)) })
        if (cfg.playlist.isEmpty()) col.addView(hint("Выбери аудиофайлы из памяти телефона. Внутрь приложения они не копируются."), lin(MATCH, WRAP))

        for ((i, tr) in cfg.playlist.withIndex()) {
            val isCur = i == player.index && player.playing
            val r = LinearLayout(ctx)
            r.orientation = LinearLayout.HORIZONTAL
            r.gravity = Gravity.CENTER_VERTICAL
            r.setPadding(dp(10), dp(6), dp(6), dp(6))
            r.background = roundBg(if (isCur) Theme.alpha(Theme.accent, 60) else Color.argb(20, 255, 255, 255), dp(10).toFloat())
            r.addView(TextView(ctx).apply {
                text = "${i + 1}.  ${tr.name}"
                textSize = 13f
                setTextColor(Color.WHITE)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }, lin(0, WRAP, 1f))
            r.addView(iconBtn("trash", Color.TRANSPARENT, Color.rgb(255, 130, 130), dp(7)) {
                if (i == player.index) player.stop()
                cfg.playlist.removeAt(i)
                if (player.index >= cfg.playlist.size) player.index = 0
                host.changed()
                rebuildSettings()
            }, lin(dp(30), dp(30)))
            r.setOnClickListener { player.play(i) }
            col.addView(r, lin(MATCH, WRAP).apply { setMargins(0, 0, 0, dp(6)) })
        }
    }

    // ================= строительные блоки =================
    private fun lbl(t: String): TextView {
        val v = TextView(ctx)
        v.text = t
        v.textSize = 14f
        v.setTextColor(Color.WHITE)
        return v
    }

    private fun sectionTitle(t: String): TextView {
        val v = TextView(ctx)
        v.text = t
        v.textSize = 12f
        v.typeface = Typeface.DEFAULT_BOLD
        v.setTextColor(Theme.accent)
        v.setPadding(0, dp(4), 0, dp(8))
        return v
    }

    private fun hint(t: String): TextView {
        val v = TextView(ctx)
        v.text = t
        v.textSize = 12f
        v.setTextColor(Color.argb(140, 255, 255, 255))
        v.setPadding(0, 0, 0, dp(10))
        return v
    }

    private fun labeled(title: String, child: View): View {
        val b = LinearLayout(ctx)
        b.orientation = LinearLayout.VERTICAL
        b.addView(lbl(title), lin(MATCH, WRAP).apply { setMargins(0, 0, 0, dp(6)) })
        b.addView(child, lin(MATCH, WRAP))
        return b
    }

    private fun smallBtn(title: String, onClick: () -> Unit): TextView {
        val t = TextView(ctx)
        t.text = title
        t.textSize = 12.5f
        t.setTextColor(Color.argb(230, 255, 255, 255))
        t.setPadding(dp(12), dp(6), dp(12), dp(6))
        t.gravity = Gravity.CENTER
        t.background = roundBg(Color.argb(34, 255, 255, 255), dp(10).toFloat())
        t.setOnClickListener { onClick() }
        return t
    }

    private fun actionButton(title: String, icon: String, onClick: () -> Unit): View {
        val fg = Theme.onAccent()
        val r = LinearLayout(ctx)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        r.setPadding(dp(12), dp(8), dp(14), dp(8))
        r.background = roundBg(Theme.accent, dp(12).toFloat())
        r.addView(IconView(ctx, icon, fg), lin(dp(18), dp(18)))
        r.addView(TextView(ctx).apply {
            text = title
            textSize = 13.5f
            setTextColor(fg)
            setPadding(dp(8), 0, 0, 0)
        }, lin(WRAP, WRAP))
        r.setOnClickListener { onClick() }
        return r
    }

    private fun iconBtn(type: String, bgColor: Int, tint: Int, pad: Int, onClick: () -> Unit): View {
        val v = IconView(ctx, type, tint)
        v.setPadding(pad, pad, pad, pad)
        v.background = circleBg(bgColor)
        v.setOnClickListener { onClick() }
        return v
    }

    private fun sliderRow(
        title: String, lo: Int, hi: Int, cur: Int, suffix: String,
        onChange: (Int) -> Unit, onDone: () -> Unit
    ): View {
        val box = LinearLayout(ctx)
        box.orientation = LinearLayout.VERTICAL
        val valueView = TextView(ctx)
        valueView.text = "$cur$suffix"
        valueView.textSize = 13f
        valueView.setTextColor(Theme.accent)
        val top = LinearLayout(ctx)
        top.orientation = LinearLayout.HORIZONTAL
        top.addView(lbl(title), lin(0, WRAP, 1f))
        top.addView(valueView, lin(WRAP, WRAP))
        box.addView(top, lin(MATCH, WRAP))

        val sb = SeekBar(ctx)
        sb.max = hi - lo
        sb.progress = (cur - lo).coerceIn(0, hi - lo)
        sb.styled()
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                valueView.text = "${p + lo}$suffix"
                if (fromUser) onChange(p + lo)
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) { onDone() }
        })
        box.addView(sb, lin(MATCH, WRAP))
        return box
    }

    private fun chipsPlain(options: List<String>, selected: String, onPick: (String) -> Unit): View =
        chips(options, selected, { it }, onPick)

    private fun chips(options: List<String>, selected: String, display: (String) -> String, onPick: (String) -> Unit): View {
        val hs = HorizontalScrollView(ctx)
        hs.isHorizontalScrollBarEnabled = false
        hs.overScrollMode = View.OVER_SCROLL_NEVER
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        val views = ArrayList<TextView>()
        var cur = selected
        fun style() {
            for ((i, v) in views.withIndex()) {
                val on = options[i] == cur
                v.background = roundBg(if (on) Theme.accent else Color.argb(28, 255, 255, 255), dp(14).toFloat())
                v.setTextColor(if (on) Theme.onAccent() else Color.argb(210, 255, 255, 255))
            }
        }
        for (opt in options) {
            val t = TextView(ctx)
            t.text = display(opt)
            t.textSize = 12.5f
            t.setPadding(dp(12), dp(6), dp(12), dp(6))
            t.setOnClickListener {
                cur = opt
                style()
                onPick(opt)
            }
            views.add(t)
            row.addView(t, lin(WRAP, WRAP).apply { setMargins(0, 0, dp(6), 0) })
        }
        style()
        hs.addView(row)
        return hs
    }

    private fun swatches(current: Int, onPick: (Int) -> Unit): View {
        val hs = HorizontalScrollView(ctx)
        hs.isHorizontalScrollBarEnabled = false
        hs.overScrollMode = View.OVER_SCROLL_NEVER
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        val views = ArrayList<View>()
        var cur = current
        fun style() {
            for ((i, v) in views.withIndex()) {
                val col = Theme.swatches[i]
                v.background = circleBg(col, if (col == cur) Color.WHITE else Color.TRANSPARENT, dp(2))
            }
        }
        for (col in Theme.swatches) {
            val v = View(ctx)
            v.setOnClickListener {
                cur = col
                style()
                onPick(col)
            }
            views.add(v)
            row.addView(v, lin(dp(30), dp(30)).apply { setMargins(0, 0, dp(8), 0) })
        }
        style()
        hs.addView(row)
        return hs
    }
}
