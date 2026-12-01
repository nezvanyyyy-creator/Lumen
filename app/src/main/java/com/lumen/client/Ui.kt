package com.lumen.client

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.SeekBar

const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

/** Короткая запись LayoutParams для LinearLayout. */
fun lin(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)

/** Смешивает два цвета: t=0 -> a, t=1 -> b. */
fun mix(a: Int, b: Int, t: Float): Int {
    fun l(x: Int, y: Int) = (x + (y - x) * t).toInt()
    return Color.argb(
        l(Color.alpha(a), Color.alpha(b)), l(Color.red(a), Color.red(b)),
        l(Color.green(a), Color.green(b)), l(Color.blue(a), Color.blue(b))
    )
}

fun roundBg(color: Int, radiusPx: Float, strokeColor: Int = 0, strokePx: Int = 0): GradientDrawable {
    val g = GradientDrawable()
    g.setColor(color)
    g.cornerRadius = radiusPx
    if (strokePx > 0) g.setStroke(strokePx, strokeColor)
    return g
}

fun circleBg(color: Int, strokeColor: Int = 0, strokePx: Int = 0): GradientDrawable {
    val g = GradientDrawable()
    g.setShape(GradientDrawable.OVAL)
    g.setColor(color)
    if (strokePx > 0) g.setStroke(strokePx, strokeColor)
    return g
}

/** Красит ползунок в акцентный цвет. */
fun SeekBar.styled() {
    progressTintList = ColorStateList.valueOf(Theme.accent)
    thumbTintList = ColorStateList.valueOf(Theme.accent)
    progressBackgroundTintList = ColorStateList.valueOf(Color.argb(80, 255, 255, 255))
}

/** Переключатель с плавной анимацией. */
class ToggleView(ctx: Context, var on: Boolean, private val onChange: (Boolean) -> Unit) : View(ctx) {
    private var t = if (on) 1f else 0f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var anim: ValueAnimator? = null

    init {
        setOnClickListener {
            toggleTo(!on, true)
            onChange(on)
        }
    }

    fun toggleTo(v: Boolean, animate: Boolean) {
        on = v
        anim?.cancel()
        val target = if (v) 1f else 0f
        if (!animate) { t = target; invalidate(); return }
        anim = ValueAnimator.ofFloat(t, target).apply {
            duration = 180
            addUpdateListener { t = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(context.dp(44), context.dp(24))
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        p.color = mix(Color.argb(90, 255, 255, 255), Theme.accent, t)
        c.drawRoundRect(0f, 0f, w, h, h / 2f, h / 2f, p)
        p.color = if (t > 0.5f) Theme.onAccent() else Color.WHITE
        val r = h / 2f - context.dp(3)
        val cx = h / 2f + (w - h) * t
        c.drawCircle(cx, h / 2f, r, p)
    }
}
