package com.anssh.study
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View

class StatsView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val lav = 0xFFC9B3FF.toInt()

    private fun t(c: Canvas, s: String, x: Float, y: Float, sz: Float, col: Int, bold: Boolean = false, al: Paint.Align = Paint.Align.LEFT) {
        p.style = Paint.Style.FILL; p.shader = null; p.textSize = sz; p.color = col
        p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT; p.textAlign = al
        c.drawText(s, x, y, p)
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(0xFF0B0720.toInt())
        val W = width.toFloat(); val H = height.toFloat(); val u = minOf(W, H); val m = u * .05f
        val pct = IntArray(32); var tot = 0; var dn = 0
        for (d in 1..31) {
            val a = Data.tasks(d).flatMap { it.items }; val k = a.count { Store.on(context, it.second) }
            tot += a.size; dn += k; pct[d] = if (a.isEmpty()) 0 else k * 100 / a.size
        }
        val td = minOf(Data.todayDay(), 31)
        var d = td; if (pct[d] < 100) d--
        var streak = 0; while (d >= 1 && pct[d] == 100) { streak++; d-- }
        var best = 1; for (i in 1..31) if (pct[i] > pct[best]) best = i
        t(c, "INSIGHTS", m, m + u * .06f, u * .06f, Color.WHITE, true)
        t(c, "December 2026 progress", m, m + u * .1f, u * .025f, lav)
        val overall = if (tot > 0) dn * 100 / tot else 0
        val tiles = listOf(Pair("OVERALL", "$overall%"), Pair("STREAK", "$streak day" + (if (streak == 1) "" else "s")), Pair("BEST DAY", "Dec $best"))
        val gap = u * .02f; val tw = (W - 2 * m - 2 * gap) / 3; val ty = m + u * .14f; val th = u * .15f
        for ((i, tl) in tiles.withIndex()) {
            val l = m + i * (tw + gap); val r = RectF(l, ty, l + tw, ty + th)
            p.style = Paint.Style.FILL; p.color = 0x22FFFFFF; c.drawRoundRect(r, u * .03f, u * .03f, p)
            t(c, tl.first, l + tw * .08f, ty + th * .32f, th * .15f, lav, true)
            t(c, tl.second, l + tw * .08f, ty + th * .75f, th * .28f, Color.WHITE, true)
        }
        val top = ty + th + u * .09f; val bottom = H - m * 2.2f
        t(c, "Completion per day", m, top - u * .03f, u * .025f, lav, true)
        val bw = (W - 2 * m) / 31f; val ch = bottom - top
        for (i in 1..31) {
            val x0 = m + (i - 1) * bw + bw * .15f; val x1 = m + i * bw - bw * .15f
            p.style = Paint.Style.FILL; p.color = 0x18FFFFFF
            c.drawRoundRect(RectF(x0, top, x1, bottom), bw * .25f, bw * .25f, p)
            val h = ch * pct[i] / 100f
            if (h > 0f) {
                p.color = if (pct[i] == 100) 0xFF7DE3A0.toInt() else 0xFFB9A2FF.toInt()
                c.drawRoundRect(RectF(x0, bottom - h, x1, bottom), bw * .25f, bw * .25f, p)
            }
            if (i == td) {
                p.style = Paint.Style.STROKE; p.strokeWidth = bw * .1f; p.color = Color.WHITE
                c.drawRoundRect(RectF(x0, top, x1, bottom), bw * .25f, bw * .25f, p)
            }
            if (i == 1 || i % 5 == 0) t(c, "$i", (x0 + x1) / 2, bottom + bw * .9f, bw * .6f, lav, false, Paint.Align.CENTER)
        }
    }
}
