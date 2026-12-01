package com.lumen.client

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

/**
 * Векторные иконки, нарисованные кодом (сетка 24x24). Никаких смайликов и картинок.
 * type: visuals, display, helper, theme, gear, back, close, play, pause, next, prev,
 *       plus, minus, trash, volume, swap
 */
class IconView(ctx: Context, private val type: String, tint: Int = Color.WHITE) : View(ctx) {
    private var tintColor = tint
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 2f
    }

    fun setTint(c: Int) { tintColor = c; invalidate() }

    private fun tri(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
        val path = Path()
        path.moveTo(x1, y1); path.lineTo(x2, y2); path.lineTo(x3, y3); path.close()
        c.drawPath(path, p)
    }

    override fun onDraw(c: Canvas) {
        val aw = width - paddingLeft - paddingRight
        val ah = height - paddingTop - paddingBottom
        val s = minOf(aw, ah) / 24f
        if (s <= 0f) return
        c.save()
        c.translate(paddingLeft + (aw - 24 * s) / 2f, paddingTop + (ah - 24 * s) / 2f)
        c.scale(s, s)
        p.color = tintColor
        p.style = Paint.Style.STROKE

        when (type) {
            "visuals" -> {
                val path = Path()
                path.moveTo(2f, 12f); path.quadTo(12f, 3f, 22f, 12f); path.quadTo(12f, 21f, 2f, 12f)
                c.drawPath(path, p)
                c.drawCircle(12f, 12f, 3.2f, p)
            }
            "display" -> {
                c.drawRoundRect(RectF(3f, 4f, 21f, 16f), 2f, 2f, p)
                c.drawLine(8f, 20f, 16f, 20f, p)
                c.drawLine(12f, 16f, 12f, 20f, p)
            }
            "helper" -> {
                c.drawLine(4f, 7f, 20f, 7f, p)
                c.drawLine(4f, 12f, 20f, 12f, p)
                c.drawLine(4f, 17f, 20f, 17f, p)
                p.style = Paint.Style.FILL
                c.drawCircle(9f, 7f, 2.4f, p)
                c.drawCircle(15f, 12f, 2.4f, p)
                c.drawCircle(8f, 17f, 2.4f, p)
            }
            "theme" -> {
                val path = Path()
                path.moveTo(12f, 3f)
                path.cubicTo(16f, 8f, 19f, 11.5f, 19f, 15f)
                path.cubicTo(19f, 18.9f, 15.9f, 22f, 12f, 22f)
                path.cubicTo(8.1f, 22f, 5f, 18.9f, 5f, 15f)
                path.cubicTo(5f, 11.5f, 8f, 8f, 12f, 3f)
                path.close()
                c.drawPath(path, p)
            }
            "gear" -> {
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val cs = cos(a).toFloat()
                    val sn = sin(a).toFloat()
                    c.drawLine(12f + cs * 7.5f, 12f + sn * 7.5f, 12f + cs * 10.5f, 12f + sn * 10.5f, p)
                }
                c.drawCircle(12f, 12f, 7.5f, p)
                c.drawCircle(12f, 12f, 3f, p)
            }
            "back" -> {
                val path = Path()
                path.moveTo(15f, 5f); path.lineTo(8f, 12f); path.lineTo(15f, 19f)
                c.drawPath(path, p)
            }
            "close" -> {
                c.drawLine(6f, 6f, 18f, 18f, p)
                c.drawLine(18f, 6f, 6f, 18f, p)
            }
            "play" -> {
                p.style = Paint.Style.FILL
                tri(c, 8f, 5f, 19f, 12f, 8f, 19f)
            }
            "pause" -> {
                p.style = Paint.Style.FILL
                c.drawRect(6f, 5f, 10f, 19f, p)
                c.drawRect(14f, 5f, 18f, 19f, p)
            }
            "next" -> {
                p.style = Paint.Style.FILL
                tri(c, 6f, 5f, 16f, 12f, 6f, 19f)
                p.style = Paint.Style.STROKE
                c.drawLine(18f, 5f, 18f, 19f, p)
            }
            "prev" -> {
                p.style = Paint.Style.FILL
                tri(c, 18f, 5f, 8f, 12f, 18f, 19f)
                p.style = Paint.Style.STROKE
                c.drawLine(6f, 5f, 6f, 19f, p)
            }
            "plus" -> {
                c.drawLine(12f, 5f, 12f, 19f, p)
                c.drawLine(5f, 12f, 19f, 12f, p)
            }
            "minus" -> c.drawLine(5f, 12f, 19f, 12f, p)
            "trash" -> {
                c.drawLine(4f, 7f, 20f, 7f, p)
                val body = Path()
                body.moveTo(6f, 7f); body.lineTo(7f, 20f); body.lineTo(17f, 20f); body.lineTo(18f, 7f)
                c.drawPath(body, p)
                val lid = Path()
                lid.moveTo(9f, 7f); lid.lineTo(9f, 4f); lid.lineTo(15f, 4f); lid.lineTo(15f, 7f)
                c.drawPath(lid, p)
            }
            "volume" -> {
                val sp = Path()
                sp.moveTo(4f, 9f); sp.lineTo(8f, 9f); sp.lineTo(13f, 5f)
                sp.lineTo(13f, 19f); sp.lineTo(8f, 15f); sp.lineTo(4f, 15f); sp.close()
                c.drawPath(sp, p)
                c.drawArc(RectF(10f, 8f, 18f, 16f), -50f, 100f, false, p)
                c.drawArc(RectF(7f, 5f, 21f, 19f), -50f, 100f, false, p)
            }
            "swap" -> {
                c.drawLine(4f, 8f, 20f, 8f, p)
                val a1 = Path()
                a1.moveTo(16f, 4f); a1.lineTo(20f, 8f); a1.lineTo(16f, 12f)
                c.drawPath(a1, p)
                c.drawLine(20f, 16f, 4f, 16f, p)
                val a2 = Path()
                a2.moveTo(8f, 12f); a2.lineTo(4f, 16f); a2.lineTo(8f, 20f)
                c.drawPath(a2, p)
            }
        }
        c.restore()
    }
}
