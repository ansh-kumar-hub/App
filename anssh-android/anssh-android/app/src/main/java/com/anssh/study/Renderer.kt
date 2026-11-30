package com.anssh.study
import android.content.Context
import android.graphics.*
import java.text.SimpleDateFormat
import java.util.*

class Hit(val r: RectF, val fn: () -> Unit)

class Renderer(private val ctx: Context) {
    var mode = 0          // 0 = day list, 1 = month overview
    var day = Data.todayDay()
    var auto = true
    private val hits = ArrayList<Hit>()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val lav = 0xFFC9B3FF.toInt()

    fun tap(x: Float, y: Float): Boolean {
        for (h in hits.reversed()) if (h.r.contains(x, y)) { h.fn(); return true }
        return false
    }

    private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false, al: Paint.Align = Paint.Align.LEFT) {
        p.style = Paint.Style.FILL; p.textSize = size; p.color = color
        p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        p.textAlign = al; c.drawText(s, x, y, p)
    }

    private fun wrap(t: String, mw: Float): List<String> {
        val o = ArrayList<String>(); var l = ""
        for (a in t.split(" ")) {
            val n = if (l.isEmpty()) a else "$l $a"
            if (p.measureText(n) > mw && l.isNotEmpty()) { o.add(l); l = a } else l = n
        }
        o.add(l); return o
    }

    private fun btn(c: Canvas, l: String, x: Float, y: Float, h: Float, fn: () -> Unit): Float {
        p.textSize = h * .5f; p.typeface = Typeface.DEFAULT_BOLD
        val w = p.measureText(l) + h * .9f
        val r = RectF(x, y, x + w, y + h)
        p.style = Paint.Style.FILL; p.color = 0x44FFFFFF
        c.drawRoundRect(r, h / 3, h / 3, p)
        text(c, l, x + w / 2, y + h * .68f, h * .5f, Color.WHITE, true, Paint.Align.CENTER)
        hits.add(Hit(r, fn)); return w + h * .3f
    }

    private fun dow(d: Int) = SimpleDateFormat("EEEE", Locale.ENGLISH).format(GregorianCalendar(2026, 11, d).time)

    fun draw(c: Canvas, W: Float, H: Float) {
        hits.clear()
        p.shader = LinearGradient(0f, 0f, W, H, 0xFF1D0F3D.toInt(), 0xFF5B34B0.toInt(), Shader.TileMode.CLAMP)
        p.style = Paint.Style.FILL; c.drawRect(0f, 0f, W, H, p); p.shader = null
        val u = minOf(W, H)
        if (mode == 0) list(c, W, H, u) else month(c, W, H, u)
    }

    private fun header(c: Canvas, W: Float, H: Float, u: Float, title: String, prog: String) {
        val m = W * .05f
        text(c, title, m, H * .075f, u * .055f, Color.WHITE, true)
        text(c, "ANSSH MASTER STUDY CALENDAR$prog", m, H * .105f, u * .02f, lav)
    }

    private fun list(c: Canvas, W: Float, H: Float, u: Float) {
        val secs = Data.tasks(day); val land = W >= H; val cols = if (land) 2 else 1
        val m = W * .05f; val gap = W * .03f; val cw = (W - 2 * m - gap * (cols - 1)) / cols
        val all = secs.flatMap { it.items }; val done = all.count { Store.on(ctx, it.second) }
        header(c, W, H, u, if (day <= 31) "DEC $day - " + dow(day).uppercase() else "JANUARY 2027", "   $done / ${all.size} done")
        val bh = u * .045f; val by = H * .12f; var bx = m
        bx += btn(c, "<", bx, by, bh) { if (day > 1) day--; auto = false }
        bx += btn(c, ">", bx, by, bh) { if (day < 32) day++; auto = false }
        bx += btn(c, "TODAY", bx, by, bh) { day = Data.todayDay(); auto = true }
        btn(c, "MONTH", bx, by, bh) { mode = 1 }
        val y0 = H * .2f
        fun lay(fs: Float, dry: Boolean): Float {
            val ys = floatArrayOf(y0, y0); val lh = fs * 1.3f
            for (s in secs) {
                val ci = if (land) s.col else 0; val X = m + ci * (cw + gap); var y = ys[ci]
                if (s.title.isNotEmpty()) {
                    if (!dry) text(c, s.title, X, y + fs * .7f, fs * .7f, lav, true)
                    y += fs * 1.1f
                }
                for (it in s.items) {
                    p.textSize = fs; p.typeface = Typeface.DEFAULT
                    val ls = wrap(it.first, cw - fs * 1.6f)
                    if (!dry) {
                        val d = Store.on(ctx, it.second); val k = it.second
                        val bt = y + lh * .1f
                        p.style = Paint.Style.STROKE; p.strokeWidth = fs * .1f; p.color = if (d) 0xFF9BE7B0.toInt() else Color.WHITE
                        c.drawRoundRect(RectF(X, bt, X + fs * .8f, bt + fs * .8f), fs * .15f, fs * .15f, p)
                        if (d) { p.style = Paint.Style.FILL; c.drawRoundRect(RectF(X + fs * .17f, bt + fs * .17f, X + fs * .63f, bt + fs * .63f), fs * .08f, fs * .08f, p) }
                        for ((i, l) in ls.withIndex()) text(c, l, X + fs * 1.3f, y + lh * (i + .85f), fs, if (d) 0xFFA99CC8.toInt() else Color.WHITE)
                        hits.add(Hit(RectF(X - fs * .3f, y, X + cw, y + lh * ls.size)) { Store.flip(ctx, k) })
                    }
                    y += lh * ls.size + fs * .3f
                }
                y += fs * .5f; ys[ci] = y
            }
            return maxOf(ys[0], ys[1])
        }
        var fs = minOf(cw / 18f, H * .04f)
        while (fs > 12f && lay(fs, true) > H * .97f) fs -= 2f
        lay(fs, false)
    }

    private fun month(c: Canvas, W: Float, H: Float, u: Float) {
        var tot = 0; var dn = 0
        for (d in 1..31) { val a = Data.tasks(d).flatMap { it.items }; tot += a.size; dn += a.count { Store.on(ctx, it.second) } }
        header(c, W, H, u, "DECEMBER 2026", "   $dn / $tot done")
        val bh = u * .045f
        btn(c, "LIST", W * .05f, H * .12f, bh) { mode = 0; auto = false }
        val gx = W * .05f; val cw = (W - 2 * gx) / 7; val top = H * .2f; val wh = u * .035f
        val names = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
        for (i in 0..6) text(c, names[i], gx + cw * i + cw / 2, top + wh * .75f, wh * .6f, lav, true, Paint.Align.CENTER)
        val ch = (H * .95f - top - wh) / 5; val td = Data.todayDay()
        for (idx in 2..33) {
            val d = idx - 1; val col = idx % 7; val row = idx / 7
            val r = RectF(gx + cw * col + 3, top + wh + ch * row + 3, gx + cw * (col + 1) - 3, top + wh + ch * (row + 1) - 3)
            val a = Data.tasks(d).flatMap { it.items }; val k = a.count { Store.on(ctx, it.second) }
            p.style = Paint.Style.FILL; p.color = if (a.isNotEmpty() && k == a.size) 0x553CCB6A else 0x22FFFFFF
            c.drawRoundRect(r, ch * .12f, ch * .12f, p)
            if (d == td) { p.style = Paint.Style.STROKE; p.strokeWidth = u * .004f; p.color = Color.WHITE; c.drawRoundRect(r, ch * .12f, ch * .12f, p) }
            text(c, if (d == 32) "JAN" else "$d", r.left + cw * .08f, r.top + ch * .3f, ch * .25f, Color.WHITE, true)
            text(c, "$k/${a.size}", r.left + cw * .08f, r.bottom - ch * .12f, ch * .17f, 0xFFD9CCFF.toInt())
            hits.add(Hit(r) { day = d; mode = 0; auto = false })
        }
    }
}
