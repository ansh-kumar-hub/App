package com.anssh.study
import android.content.Context
import android.graphics.*
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.*

class Hit(val r: RectF, val fn: () -> Unit)

class Renderer(private val ctx: Context) {
    var mode = 0          // 0 = day list, 1 = month overview
    var day = Data.todayDay()
    var auto = true
    private val hits = ArrayList<Hit>()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val white = Color.WHITE
    private val lav = 0xFFC9B3FF.toInt()
    private val dark = 0xFF1A0F3F.toInt()
    private val pink = 0xFFFF8FB8.toInt()
    private val blue = 0xFF7FB2FF.toInt()
    private val green = 0xFF7DE3A0.toInt()
    private val violet = 0xFFB9A2FF.toInt()
    private val amber = 0xFFFFC66B.toInt()
    private val red = 0xFFFF6B6B.toInt()
    private val teal = 0xFF5EE0D0.toInt()
    private val cyan = 0xFF4DE8FF.toInt()
    private val pastel = intArrayOf(0xFFFF9EC4.toInt(), 0xFF8EC5FF.toInt(), 0xFF9BE8A8.toInt(), 0xFFFFD98A.toInt(), 0xFFC6A8FF.toInt())
    private val fLight: Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    private val fMed: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val fReg: Typeface = Typeface.DEFAULT
    private val fBold: Typeface = Typeface.DEFAULT_BOLD

    private fun cheer(k: String) {
        if (!Store.on(ctx, k)) return
        val all = Data.tasks(day).flatMap { it.items }
        val full = all.all { Store.on(ctx, it.second) }
        Sfx.play(ctx, if (full) "fanfare" else "pop")
        Alpha.onTick(ctx, full)
    }

    fun tap(x: Float, y: Float): Boolean {
        for (h in hits.reversed()) if (h.r.contains(x, y)) { h.fn(); return true }
        return false
    }

    // ---------- paint helpers ----------
    private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, tf: Typeface = fReg, al: Paint.Align = Paint.Align.LEFT, ls: Float = 0f) {
        p.style = Paint.Style.FILL; p.shader = null; p.textSize = size; p.color = color
        p.typeface = tf; p.textAlign = al; p.letterSpacing = ls
        c.drawText(s, x, y, p); p.letterSpacing = 0f
    }

    private fun tw(s: String, size: Float, tf: Typeface = fReg, ls: Float = 0f): Float {
        p.textSize = size; p.typeface = tf; p.letterSpacing = ls
        val w = p.measureText(s); p.letterSpacing = 0f; return w
    }

    private fun fitSize(s: String, sz: Float, mw: Float, tf: Typeface, ls: Float = 0f): Float {
        var z = sz
        while (z > 8f && tw(s, z, tf, ls) > mw) z *= .95f
        return z
    }

    private fun wrap(t: String, mw: Float, fs: Float): List<String> {
        val o = ArrayList<String>(); var l = ""
        for (a in t.split(" ")) {
            val n = if (l.isEmpty()) a else "$l $a"
            if (tw(n, fs) > mw && l.isNotEmpty()) { o.add(l); l = a } else l = n
        }
        o.add(l); return o
    }

    private fun glass(c: Canvas, r: RectF, rad: Float, a: Int = 0x24) {
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(r.left, r.top, r.right, r.bottom, (a shl 24) or 0xFFFFFF, ((a / 3) shl 24) or 0xFFFFFF, Shader.TileMode.CLAMP)
        c.drawRoundRect(r, rad, rad, p); p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = maxOf(1.5f, rad * .035f); p.color = 0x33FFFFFF
        c.drawRoundRect(r, rad, rad, p); p.style = Paint.Style.FILL
    }

    private fun tick(c: Canvas, cx: Float, cy: Float, s: Float, col: Int) {
        path.reset()
        path.moveTo(cx - s * .5f, cy); path.lineTo(cx - s * .12f, cy + s * .38f); path.lineTo(cx + s * .5f, cy - s * .36f)
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = s * .2f
        p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND; p.color = col
        c.drawPath(path, p)
        p.strokeCap = Paint.Cap.BUTT; p.style = Paint.Style.FILL
    }

    private fun bw(l: String, bh: Float) = tw(l, bh * .42f, fMed, .08f) + bh * .9f

    private fun pill(c: Canvas, l: String, x: Float, y: Float, bh: Float, fn: () -> Unit) {
        val w = bw(l, bh); val r = RectF(x, y, x + w, y + bh)
        glass(c, r, bh / 2, 0x30)
        text(c, l, x + w / 2, y + bh * .66f, bh * .42f, white, fMed, Paint.Align.CENTER, .08f)
        hits.add(Hit(r, fn))
    }

    private fun ring(c: Canvas, cx: Float, cy: Float, rad: Float, done: Int, tot: Int) {
        val sw = rad * .16f; val r = RectF(cx - rad, cy - rad, cx + rad, cy + rad)
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = sw; p.strokeCap = Paint.Cap.ROUND
        p.color = 0x26FFFFFF; c.drawArc(r, 0f, 360f, false, p)
        if (done > 0 && tot > 0) {
            val sg = SweepGradient(cx, cy, intArrayOf(pink, violet, blue, pink), null)
            val mx = Matrix(); mx.postRotate(-90f, cx, cy); sg.setLocalMatrix(mx)
            p.shader = sg; c.drawArc(r, -90f, 360f * done / tot, false, p); p.shader = null
        }
        p.strokeCap = Paint.Cap.BUTT; p.style = Paint.Style.FILL
        val pct = if (tot > 0) done * 100 / tot else 0
        text(c, "$pct%", cx, cy + rad * .18f, rad * .6f, white, fMed, Paint.Align.CENTER)
        text(c, "$done / $tot", cx, cy + rad * .55f, rad * .24f, lav, fReg, Paint.Align.CENTER)
    }

    // ---------- background ----------
    private fun glow(c: Canvas, cx: Float, cy: Float, r: Float, col: Int) {
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(cx, cy, r, col, col and 0x00FFFFFF, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, p); p.shader = null
    }

    private fun hex(c: Canvas, cx: Float, cy: Float, r: Float) {
        path.reset()
        for (i in 0..5) {
            val a = Math.toRadians(60.0 * i + 30.0)
            val x = cx + r * Math.cos(a).toFloat(); val y = cy + r * Math.sin(a).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = r * .045f; p.color = 0x1AFFFFFF
        c.drawPath(path, p)
        p.style = Paint.Style.FILL; p.color = 0x26FFFFFF
        for (i in 0..5) {
            val a = Math.toRadians(60.0 * i + 30.0)
            c.drawCircle(cx + r * Math.cos(a).toFloat(), cy + r * Math.sin(a).toFloat(), r * .07f, p)
        }
    }

    private fun molecule(c: Canvas, cx: Float, cy: Float, r: Float) {
        hex(c, cx, cy, r); hex(c, cx + r * 1.732f, cy, r)
        p.style = Paint.Style.STROKE; p.strokeWidth = r * .045f; p.color = 0x1AFFFFFF
        c.drawLine(cx, cy - r, cx - r * .4f, cy - r * 1.7f, p)
        p.style = Paint.Style.FILL; p.color = 0x26FFFFFF
        c.drawCircle(cx - r * .4f, cy - r * 1.7f, r * .1f, p)
    }

    private fun renderBg(c: Canvas, W: Float, H: Float, u: Float) {
        val bmp = Themes.bitmap(ctx, Store.num(ctx, "theme", 0), W >= H, W.toInt(), H.toInt())
        p.style = Paint.Style.FILL; p.shader = null
        if (bmp != null) {
            val sc = maxOf(W / bmp.width, H / bmp.height)
            val sw = W / sc; val sh = H / sc
            val src = Rect(((bmp.width - sw) / 2).toInt(), ((bmp.height - sh) / 2).toInt(), ((bmp.width + sw) / 2).toInt(), ((bmp.height + sh) / 2).toInt())
            p.isFilterBitmap = true
            c.drawBitmap(bmp, src, RectF(0f, 0f, W, H), p)
            p.color = 0x66000000; c.drawRect(0f, 0f, W, H, p)
        } else {
            p.shader = LinearGradient(0f, 0f, W, H, intArrayOf(0xFF0B0720.toInt(), 0xFF1A0F3F.toInt(), 0xFF2E1A6B.toInt()), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, W, H, p); p.shader = null
            glow(c, W * .9f, H * .05f, u * .8f, 0x668B5CF6)
            glow(c, W * .02f, H * 1.0f, u * .75f, 0x55EC4899)
            glow(c, W * .55f, H * .55f, u * .9f, 0x226366F1)
        }
    }

    private var bgBmp: Bitmap? = null
    private var bgKey = ""
    private var animOn = true

    private fun particles(c: Canvas, W: Float, H: Float, u: Float) {
        val tm = System.currentTimeMillis() / 1000.0
        p.shader = null; p.style = Paint.Style.FILL
        for (i in 0 until 36) {
            val sx = ((i * 7919) % 1000) / 1000.0; val sy = ((i * 104729) % 1000) / 1000.0; val sp = .01 + (i % 5) * .004
            val x = (((sx + tm * sp * .3) % 1.0) * W).toFloat()
            val y = (((((sy - tm * sp * .5) % 1.0) + 1.0) % 1.0) * H).toFloat()
            val a = (.2 + .2 * Math.sin(tm * 1.3 + i)).toFloat()
            p.color = ((a * 255).toInt() shl 24) or 0xFFFFFF
            c.drawCircle(x, y, u * (.0018f + (i % 4) * .0011f), p)
        }
    }

    private fun bg(c: Canvas, W: Float, H: Float, u: Float) {
        val key = "" + Store.num(ctx, "theme", 0) + "." + Store.num(ctx, "wallv", 0) + "/" + W.toInt() + "x" + H.toInt()
        if (bgBmp == null || key != bgKey) {
            bgBmp = try {
                val nb = Bitmap.createBitmap(maxOf(1, W.toInt()), maxOf(1, H.toInt()), Bitmap.Config.ARGB_8888)
                renderBg(Canvas(nb), W, H, u); nb
            } catch (e: Throwable) { null }
            bgKey = key
        }
        val b = bgBmp
        if (b != null) { p.shader = null; c.drawBitmap(b, 0f, 0f, null) } else renderBg(c, W, H, u)
        if (animOn) particles(c, W, H, u)
        molecule(c, W * .80f, H * .84f, u * .10f)
        molecule(c, W * .06f, H * .30f, u * .07f)
    }

    private fun drawAlphaEmo(c: Canvas, x: Float, y: Float, s: Float) {
        val emo = Alpha.emotion(ctx)
        if (!Sprites.draw(ctx, c, emo, x, y, s, animOn)) drawAlpha(c, x, y, s, Alpha.moodInt(emo))
    }

    fun alpha(c: Canvas, x: Float, y: Float, s: Float) { animOn = true; drawAlphaEmo(c, x, y, s) }
    fun background(c: Canvas, W: Float, H: Float) { animOn = true; bg(c, W, H, minOf(W, H)) }

    private fun dow(d: Int) = SimpleDateFormat("EEEE", Locale.ENGLISH).format(GregorianCalendar(2026, 11, d).time)

    private fun accent(s: Sec, i: Int, label: String): Int = when {
        s.title == "CHEMISTRY" -> if (day <= 9) pink else if (day <= 17) blue else green
        s.title == "MATHEMATICS" -> violet
        s.title == "PAPER" -> amber
        s.title == "TEST" -> if (label.startsWith("QFT")) blue else red
        s.title == "DAILY QUESTIONS" -> teal
        s.title == "DAILY FORMULA REVISION" -> pastel[i % 5]
        label.contains("QFT") -> blue
        label.contains("ExamGOAL") -> red
        else -> amber
    }

    fun draw(c: Canvas, W: Float, H: Float) {
        hits.clear(); boxes.clear()
        Plan.load(ctx)
        animOn = Store.flag(ctx, "anim", true)
        val u = minOf(W, H)
        bg(c, W, H, u)
        when (mode) { 0 -> list(c, W, H, u); 1 -> month(c, W, H, u); else -> plan(c, W, H, u) }
    }

    // ---------- clock + header; returns the content area ----------
    private fun drawClock(c: Canvas, x: Float, y: Float, size: Float, t: String, ap: String) {
        text(c, t, x, y, size, white, fLight)
        val w = tw(t, size, fLight)
        if (ap.isNotEmpty()) text(c, ap, x + w + size * .1f, y, size * .26f, lav, fMed, ls = .1f)
    }

    private fun chrome(c: Canvas, W: Float, H: Float, u: Float, title: String, sub: String, done: Int, tot: Int): RectF {
        val land = W >= H
        val now = Date(); val h24 = DateFormat.is24HourFormat(ctx)
        val clock = SimpleDateFormat(if (h24) "HH:mm" else "h:mm", Locale.US).format(now)
        val ap = if (h24) "" else SimpleDateFormat("a", Locale.US).format(now).uppercase()
        val dateS = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.ENGLISH).format(now)
        val m = u * .045f; val bh = u * .05f
        val nav = when (mode) { 0 -> listOf("<", ">", "TODAY", "MONTH", "PLAN"); 1 -> listOf("LIST", "PLAN"); else -> listOf("LIST", "MONTH") }
        fun go(l: String) {
            when (l) {
                "<" -> { if (day > 1) day--; auto = false }
                ">" -> { if (day < 32) day++; auto = false }
                "TODAY" -> { day = Data.todayDay(); auto = true }
                "MONTH" -> { mode = 1 }
                "PLAN" -> { mode = 2 }
                else -> { mode = 0; auto = false }
            }
        }
        val lbl = "ANSSH MASTER STUDY CALENDAR"
        if (land) {
            val pw = W * .30f; val x0 = m + pw * .08f; val inner = pw * .84f
            glass(c, RectF(m, m, m + pw, H - m), u * .04f, 0x1C)
            text(c, lbl, x0, m + u * .055f, fitSize(lbl, u * .0165f, inner, fMed, .14f), lav, fMed, ls = .14f)
            val cs = minOf(pw * .25f, u * .14f); val cy = m + u * .055f + cs * 1.15f
            drawClock(c, x0, cy, cs, clock, ap)
            text(c, dateS, x0, cy + cs * .38f, fitSize(dateS, cs * .2f, inner, fReg), lav)
            val dy = cy + cs * .62f
            p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = 0x33FFFFFF
            c.drawLine(x0, dy, x0 + inner, dy, p); p.style = Paint.Style.FILL
            val z = fitSize(title, cs * .62f, inner, fBold); val ty = dy + z * 1.35f
            text(c, title, x0, ty, z, white, fBold)
            text(c, sub, x0, ty + cs * .28f, fitSize(sub, cs * .17f, inner, fMed, .2f), violet, fMed, ls = .2f)
            val rad = minOf(pw * .17f, u * .09f)
            ring(c, m + pw / 2, ty + cs * .28f + rad * 1.35f, rad, done, tot)
            val y2 = H - m - u * .04f - bh; val y1 = y2 - bh * 1.35f
            val rows = if (mode == 0) listOf(nav.take(3), nav.drop(3)) else listOf(emptyList<String>(), nav)
            for ((ri, row) in rows.withIndex()) {
                var x = x0
                for (l in row) { pill(c, l, x, if (ri == 0) y1 else y2, bh) { go(l) }; x += bw(l, bh) + bh * .3f }
            }
            return RectF(m + pw + m, m, W - m, H - m)
        } else {
            val cs = u * .14f; val ly = m + u * .03f
            text(c, lbl, m, ly, fitSize(lbl, u * .02f, W - 2 * m, fMed, .14f), lav, fMed, ls = .14f)
            val cb = ly + cs * 1.1f
            drawClock(c, m, cb, cs, clock, ap)
            text(c, dateS, m, cb + cs * .34f, cs * .2f, lav)
            val rad = u * .085f
            ring(c, W - m - rad * 1.15f, m + rad * 1.3f, rad, done, tot)
            val ty = cb + cs * .34f + u * .09f
            var total = 0f
            for (l in nav) total += bw(l, bh) + bh * .3f
            val z = fitSize(title, u * .075f, W - 2 * m - total - m, fBold)
            text(c, title, m, ty, z, white, fBold)
            text(c, sub, m, ty + u * .032f, u * .02f, violet, fMed, ls = .2f)
            var x = W - m - total
            for (l in nav) { pill(c, l, x, ty - z * .35f - bh / 2, bh) { go(l) }; x += bw(l, bh) + bh * .3f }
            return RectF(m, ty + u * .075f, W - m, H - m)
        }
    }

    val boxes = LinkedHashMap<String, RectF>()

    // draws one section moved and scaled by the saved layout; tap areas move with it
    private fun <T> sec(c: Canvas, id: String, W: Float, H: Float, box: RectF, f: () -> T): T {
        val o = if (W >= H) "L" else "P"
        val m = Matrix()
        val s = Store.num(ctx, "l_s_${id}_$o", 100) / 100f
        m.setScale(s, s, box.left, box.top)
        m.postTranslate(Store.num(ctx, "l_x_${id}_$o", 0) * W / 1000f, Store.num(ctx, "l_y_${id}_$o", 0) * H / 1000f)
        val start = hits.size
        c.save(); c.concat(m)
        val out = f()
        c.restore()
        for (i in start until hits.size) m.mapRect(hits[i].r)
        boxes[id] = RectF(box).also { m.mapRect(it) }
        return out
    }

    private fun countdown(c: Canvas, r: RectF, ev: List<String>) {
        glass(c, r, r.height() * .2f, 0x24)
        val w = r.width() / ev.size
        for ((i, e) in ev.withIndex()) {
            val x = r.left + w * (i + .5f); val n = Events.left(e); val name = e.substringAfter("|")
            val big = if (n == 0) "TODAY" else "$n DAYS"
            text(c, big, x, r.top + r.height() * .52f, fitSize(big, r.height() * .38f, w * .9f, fBold), cyan, fBold, Paint.Align.CENTER)
            text(c, name, x, r.top + r.height() * .82f, fitSize(name, r.height() * .2f, w * .9f, fMed), white, fMed, Paint.Align.CENTER)
        }
    }

    // ---------- day list ----------
    private fun list(c: Canvas, W: Float, H: Float, u: Float) {
        val secs = Data.tasks(day); val land = W >= H
        val all = secs.flatMap { it.items }; val done = all.count { Store.on(ctx, it.second) }
        val m = u * .045f
        val headBox = if (land) RectF(m, m, m + W * .30f, H - m) else RectF(m, m, W - m, m + u * .38f)
        val R0 = sec(c, "head", W, H, headBox) { chrome(c, W, H, u, if (day <= 31) "DEC $day" else "JAN 2027", if (day <= 31) dow(day).uppercase() else "TESTS AND PAPERS", done, all.size) }
        val aH = if (land) minOf(u * .22f, R0.height() * .27f) else u * .27f
        val R = sec(c, "alpha", W, H, RectF(R0.left, R0.top, R0.right, R0.top + aH)) { alphaCard(c, R0, u, land) }
        val ev = Events.all(ctx).filter { Events.left(it) >= 0 }.take(3)
        if (ev.isNotEmpty()) {
            val box = RectF(R.left, R.bottom - u * .13f, R.right, R.bottom)
            sec(c, "count", W, H, box) { countdown(c, box, ev) }
            R.bottom = box.top - u * .02f
        }
        val cols = if (land) 2 else 1; val gapC = u * .025f
        val cw = (R.width() - gapC * (cols - 1)) / cols
        val colOf = IntArray(secs.size)
        if (land) { var acc = 0; for ((i, s) in secs.withIndex()) { colOf[i] = if (acc * 2 < all.size) 0 else 1; acc += s.items.size } }
        fun lay(fs: Float, dry: Boolean): Float {
            val pd = fs * .75f; val lh = fs * 1.35f; val gp = fs * .6f
            val ys = FloatArray(cols) { R.top }
            for ((si, s) in secs.withIndex()) {
                val ci = colOf[si]; val X = R.left + ci * (cw + gapC)
                val wr = s.items.map { wrap(it.first, cw - 2 * pd - fs * 1.2f, fs) }
                var ih = if (s.title.isNotEmpty()) fs * 1.2f else 0f
                for (w in wr) ih += lh * w.size + fs * .25f
                val y0 = ys[ci]; val chH = ih + 2 * pd - fs * .25f
                if (!dry) {
                    glass(c, RectF(X, y0, X + cw, y0 + chH), fs * .9f, 0x24)
                    var y = y0 + pd
                    if (s.title.isNotEmpty()) {
                        val ac = accent(s, 0, s.items[0].first)
                        p.shader = null; p.style = Paint.Style.FILL; p.color = ac
                        c.drawCircle(X + pd + fs * .14f, y + fs * .42f, fs * .14f, p)
                        text(c, s.title, X + pd + fs * .5f, y + fs * .62f, fs * .6f, ac, fBold, ls = .12f)
                        y += fs * 1.2f
                    }
                    for ((i, it) in s.items.withIndex()) {
                        val k = it.second; val d = Store.on(ctx, k); val ac = accent(s, i, it.first); val n = wr[i].size
                        val cx = X + pd + fs * .45f; val cy = y + lh * .5f
                        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = fs * .1f; p.color = ac
                        c.drawCircle(cx, cy, fs * .4f, p)
                        if (d) { p.style = Paint.Style.FILL; p.color = ac; c.drawCircle(cx, cy, fs * .4f, p); tick(c, cx, cy, fs * .4f, dark) }
                        val tc = if (d) 0x99FFFFFF.toInt() else white
                        val tx = X + pd + fs * 1.2f
                        for ((j, l) in wr[i].withIndex()) {
                            val by = y + lh * (j + .78f)
                            text(c, l, tx, by, fs, tc)
                            if (d) { p.style = Paint.Style.STROKE; p.strokeWidth = fs * .06f; p.color = tc; c.drawLine(tx, by - fs * .3f, tx + tw(l, fs), by - fs * .3f, p); p.style = Paint.Style.FILL }
                        }
                        hits.add(Hit(RectF(X, y - fs * .1f, X + cw, y + lh * n + fs * .1f)) { Store.flip(ctx, k); cheer(k) })
                        y += lh * n + fs * .25f
                    }
                }
                ys[ci] = y0 + chH + gp
            }
            return ys.maxOrNull() ?: 0f
        }
        var fs = minOf(cw / 15f, H * .042f)
        while (fs > 11f && lay(fs, true) > R.bottom) fs -= 2f
        sec(c, "tasks", W, H, R) { lay(fs, false) }
    }

    // ---------- ALPHA robot ----------
    private fun drawAlpha(c: Canvas, x: Float, y0: Float, S: Float, mood: Int) {
        val tm = System.currentTimeMillis()
        val bob = if (animOn) (Math.sin(tm / 650.0) * S * .018).toFloat() else (if (Calendar.getInstance().get(Calendar.MINUTE) % 2 == 0) 0f else S * .012f)
        val blink = animOn && (tm % 3600L) < 140L
        val y = y0 - bob
        fun r(l: Float, t: Float, rt: Float, b: Float) = RectF(x + l * S, y + t * S, x + rt * S, y + b * S)
        fun vg(rc: RectF, a: Int, b: Int) { p.style = Paint.Style.FILL; p.shader = LinearGradient(0f, rc.top, 0f, rc.bottom, a, b, Shader.TileMode.CLAMP) }
        fun solid(col: Int) { p.shader = null; p.style = Paint.Style.FILL; p.color = col }
        glow(c, x + S * .5f, y0 + S * .95f, S * .34f, 0x3300E5FF)
        solid(0x55000000); c.drawOval(r(.33f, .925f, .67f, .965f), p)
        for (sd in 0..1) {
            val left = sd == 0
            c.save()
            c.rotate(if (left) 14f else -14f, x + (if (left) .245f else .755f) * S, y + .49f * S)
            val a = if (left) r(.19f, .48f, .30f, .78f) else r(.70f, .48f, .81f, .78f)
            vg(a, 0xFFE4E7F0.toInt(), 0xFFB4BBCE.toInt())
            c.drawRoundRect(a, S * .055f, S * .055f, p)
            c.restore()
        }
        val b = r(.27f, .44f, .73f, .86f); vg(b, 0xFFF4F6FB.toInt(), 0xFFBCC3D5.toInt()); c.drawOval(b, p)
        path.reset()
        path.moveTo(x + .29f * S, y + .63f * S); path.lineTo(x + .39f * S, y + .65f * S); path.lineTo(x + .41f * S, y + .68f * S)
        path.lineTo(x + .60f * S, y + .68f * S); path.lineTo(x + .62f * S, y + .65f * S); path.lineTo(x + .71f * S, y + .63f * S)
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = S * .008f; p.color = 0x66707A98
        c.drawPath(path, p)
        solid(0x66FFFFFF); c.drawOval(r(.31f, .49f, .37f, .60f), p)
        solid(0xFFA9B0C4.toInt()); c.drawRoundRect(r(.42f, .40f, .58f, .47f), S * .03f, S * .03f, p)
        solid(0xFFC3C9DA.toInt())
        c.drawRoundRect(r(.15f, .20f, .22f, .33f), S * .03f, S * .03f, p); c.drawRoundRect(r(.78f, .20f, .85f, .33f), S * .03f, S * .03f, p)
        val h = r(.20f, .12f, .80f, .43f); vg(h, 0xFFF8F9FD.toInt(), 0xFFC7CCDD.toInt()); c.drawRoundRect(h, S * .1f, S * .1f, p)
        solid(0xFFE2E5EF.toInt()); c.drawRoundRect(r(.40f, .075f, .60f, .125f), S * .025f, S * .025f, p)
        solid(0xFFAEB5C8.toInt()); c.drawRoundRect(r(.23f, .15f, .77f, .40f), S * .07f, S * .07f, p)
        val sc = r(.245f, .165f, .755f, .385f)
        p.style = Paint.Style.FILL
        p.shader = RadialGradient(x + .5f * S, y + .27f * S, S * .3f, 0xFF1E3E5C.toInt(), 0xFF0A1422.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(sc, S * .06f, S * .06f, p)
        p.shader = null
        val ey = y + .27f * S; val er = S * .034f
        for (sx in listOf(.38f, .62f)) {
            val ex = x + sx * S
            when (if (blink) 3 else mood) {
                1 -> { p.style = Paint.Style.STROKE; p.strokeWidth = S * .014f; p.strokeCap = Paint.Cap.ROUND; p.color = cyan
                       c.drawArc(RectF(ex - er, ey - er * .6f, ex + er, ey + er * 1.4f), 180f, 180f, false, p); p.strokeCap = Paint.Cap.BUTT }
                2 -> { solid(cyan); c.drawCircle(ex, ey, er * .8f, p) }
                3 -> { p.style = Paint.Style.STROKE; p.strokeWidth = S * .014f; p.strokeCap = Paint.Cap.ROUND; p.color = cyan
                       c.drawLine(ex - er, ey, ex + er, ey, p); p.strokeCap = Paint.Cap.BUTT }
                else -> { solid(cyan); c.drawArc(RectF(ex - er, ey - er, ex + er, ey + er), 180f, 180f, true, p) }
            }
        }
        val mx = x + .5f * S; val my = y + .315f * S
        when (mood) {
            0 -> { solid(cyan); c.drawArc(RectF(mx - S * .03f, my - S * .03f, mx + S * .03f, my + S * .03f), 0f, 180f, true, p) }
            1 -> { solid(cyan); c.drawArc(RectF(mx - S * .045f, my - S * .045f, mx + S * .045f, my + S * .045f), 0f, 180f, true, p) }
            else -> { p.style = Paint.Style.STROKE; p.strokeWidth = S * .012f; p.strokeCap = Paint.Cap.ROUND; p.color = cyan
                      c.drawLine(mx - S * .03f, my + S * .01f, mx + S * .03f, my + S * .01f, p); p.strokeCap = Paint.Cap.BUTT }
        }
        if (mood == 2) {
            p.style = Paint.Style.STROKE; p.strokeWidth = S * .012f; p.strokeCap = Paint.Cap.ROUND; p.color = cyan
            c.drawLine(x + .33f * S, y + .205f * S, x + .42f * S, y + .225f * S, p)
            c.drawLine(x + .67f * S, y + .205f * S, x + .58f * S, y + .225f * S, p)
            p.strokeCap = Paint.Cap.BUTT
        }
        if (mood == 3) {
            text(c, "Z", x + .80f * S, y + .12f * S, S * .10f, cyan, fBold)
            text(c, "z", x + .89f * S, y + .05f * S, S * .07f, cyan, fBold)
        }
        p.style = Paint.Style.FILL
    }

    private fun alphaCard(c: Canvas, R: RectF, u: Float, land: Boolean): RectF {
        val nw = Plan.now(); val cur = nw.cur
        val hA = if (land) minOf(u * .22f, R.height() * .27f) else u * .27f
        val card = RectF(R.left, R.top, R.right, R.top + hA)
        glass(c, card, hA * .2f, 0x22)
        val mood = if (cur == null) 3 else if (cur.kind == 1) 1 else if (cur.kind == 2) 2 else 0
        val rs = hA * .94f
        drawAlphaEmo(c, card.left + hA * .05f, card.top + (hA - rs) / 2, rs)
        hits.add(Hit(RectF(card.left, card.top, card.left + rs + hA * .1f, card.bottom)) { Alpha.poke(ctx) })
        val tx = card.left + rs + hA * .14f; val mw = card.right - hA * .12f - tx
        val hd = "ALPHA  -  NOW"
        text(c, hd, tx, card.top + hA * .22f, fitSize(hd, hA * .11f, mw, fMed, .16f), cyan, fMed, ls = .16f)
        val name = cur?.name ?: "No task scheduled"
        text(c, name, tx, card.top + hA * .47f, fitSize(name, hA * .24f, mw, fBold), white, fBold)
        val info = if (cur != null) Plan.fmt(cur.start) + " - " + Plan.fmt(cur.end) + "   " + Plan.dur(nw.minsLeft) + " left   |   Next: " + nw.next.name else "Next task starts in " + Plan.dur(nw.untilNext)
        text(c, info, tx, card.top + hA * .63f, fitSize(info, hA * .12f, mw, fReg), lav)
        val by = card.top + hA * .70f; val bh = hA * .055f
        p.shader = null; p.style = Paint.Style.FILL; p.color = 0x26FFFFFF
        c.drawRoundRect(RectF(tx, by, tx + mw, by + bh), bh / 2, bh / 2, p)
        if (cur != null && nw.frac > 0f) {
            p.shader = LinearGradient(tx, 0f, tx + mw, 0f, cyan, violet, Shader.TileMode.CLAMP)
            c.drawRoundRect(RectF(tx, by, tx + mw * nw.frac, by + bh), bh / 2, bh / 2, p); p.shader = null
        }
        val bub = "\u201C" + Alpha.line(ctx) + "\u201D"
        text(c, bub, tx, card.top + hA * .90f, fitSize(bub, hA * .115f, mw, fMed), 0xFFFFFFFF.toInt(), fMed)
        return RectF(R.left, R.top + hA + u * .02f, R.right, R.bottom)
    }

    private fun slotAccent(s: Slot): Int = when {
        s.name.contains("Break") -> green
        s.name.contains("Chemistry") || s.name.startsWith("IOC") || s.name.startsWith("OC") -> pink
        s.name.contains("Maths") -> violet
        s.name.contains("Physics") -> blue
        s.name.contains("Paper") -> amber
        else -> teal
    }

    // ---------- timetable view ----------
    private fun plan(c: Canvas, W: Float, H: Float, u: Float) {
        val all = Data.tasks(day).flatMap { it.items }; val done = all.count { Store.on(ctx, it.second) }
        val R0 = chrome(c, W, H, u, "TIMETABLE", "DAILY PLAN", done, all.size)
        val R = alphaCard(c, R0, u, W >= H)
        val nw = Plan.now(); val n = Plan.slots.size
        glass(c, R, u * .03f, 0x1C)
        val pd = u * .02f; val rh = (R.height() - 2 * pd) / n
        val fs = minOf(rh * .5f, R.width() / 34f)
        val tx = R.left + pd * 1.5f + fs * 1.2f
        val nx = tx + tw("12:30 AM - 12:30 AM", fs) + fs * 1.5f
        for ((i, s) in Plan.slots.withIndex()) {
            val y = R.top + pd + rh * i; val ac = slotAccent(s)
            val cur = nw.cur === s; val past = nw.t >= s.end
            if (cur) {
                val rr = RectF(R.left + pd * .6f, y + rh * .06f, R.right - pd * .6f, y + rh * .94f)
                p.shader = null; p.style = Paint.Style.FILL; p.color = (0x33 shl 24) or (ac and 0xFFFFFF)
                c.drawRoundRect(rr, rh * .3f, rh * .3f, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = u * .003f; p.color = ac
                c.drawRoundRect(rr, rh * .3f, rh * .3f, p); p.style = Paint.Style.FILL
            }
            val a = if (past) 0x77 else 0xFF
            p.shader = null; p.style = Paint.Style.FILL; p.color = (a shl 24) or (ac and 0xFFFFFF)
            c.drawCircle(R.left + pd * 1.5f + fs * .3f, y + rh * .5f, fs * .26f, p)
            val by = y + rh * .5f + fs * .35f
            text(c, Plan.fmt(s.start) + " - " + Plan.fmt(s.end), tx, by, fs, if (past) 0x88C9B3FF.toInt() else lav)
            text(c, s.name, nx, by, fs, if (past) 0x88FFFFFF.toInt() else white, if (cur) fBold else fReg)
            if (cur) text(c, "NOW", R.right - pd * 1.5f, by, fs * .8f, ac, fBold, Paint.Align.RIGHT, .12f)
        }
    }

    // ---------- month overview ----------
    private fun month(c: Canvas, W: Float, H: Float, u: Float) {
        var tot = 0; var dn = 0
        for (d in 1..31) { val a = Data.tasks(d).flatMap { it.items }; tot += a.size; dn += a.count { Store.on(ctx, it.second) } }
        val R = chrome(c, W, H, u, "DECEMBER", "2026 MONTH OVERVIEW", dn, tot)
        val gap = u * .012f; val wh = u * .04f
        val cw = (R.width() - gap * 6) / 7
        val names = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
        for (i in 0..6) text(c, names[i], R.left + i * (cw + gap) + cw / 2, R.top + wh * .7f, wh * .5f, if (i == 0) pink else lav, fMed, Paint.Align.CENTER, .1f)
        val gt = R.top + wh; val ch = (R.bottom - gt - gap * 4) / 5
        val td = Data.todayDay(); val glowA = intArrayOf(0xE6, 0x40, 0x20)
        for (idx in 2..33) {
            val d = idx - 1; val col = idx % 7; val row = idx / 7
            val r = RectF(R.left + col * (cw + gap), gt + row * (ch + gap), R.left + col * (cw + gap) + cw, gt + row * (ch + gap) + ch)
            val a = Data.tasks(d).flatMap { it.items }; val k = a.count { Store.on(ctx, it.second) }
            val full = a.isNotEmpty() && k == a.size; val rad = minOf(cw, ch) * .16f
            glass(c, r, rad, if (full) 0x30 else 0x1C)
            if (full) { p.shader = null; p.style = Paint.Style.FILL; p.color = 0x2E7DE3A0; c.drawRoundRect(r, rad, rad, p) }
            if (d == td) {
                for (g in 0..2) {
                    p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = u * .0035f + g * u * .004f
                    p.color = (glowA[g] shl 24) or 0xFFFFFF
                    val e = g * 2f
                    c.drawRoundRect(RectF(r.left - e, r.top - e, r.right + e, r.bottom + e), rad + e, rad + e, p)
                }
                p.style = Paint.Style.FILL
            }
            val ns = minOf(cw * .3f, ch * .34f)
            val colr = if (d == 32) amber else if (col == 0) pink else white
            text(c, if (d == 32) "JAN" else "$d", r.left + cw * .1f, r.top + ch * .1f + ns * .85f, ns, colr, fMed)
            text(c, "$k/${a.size}", r.right - cw * .1f, r.top + ch * .1f + ns * .8f, ns * .42f, lav, fReg, Paint.Align.RIGHT)
            val bh2 = ch * .07f; val bx0 = r.left + cw * .1f; val bx1 = r.right - cw * .1f; val by = r.bottom - ch * .15f
            p.shader = null; p.style = Paint.Style.FILL; p.color = 0x26FFFFFF
            c.drawRoundRect(RectF(bx0, by, bx1, by + bh2), bh2 / 2, bh2 / 2, p)
            if (k > 0) { p.color = if (full) green else violet; c.drawRoundRect(RectF(bx0, by, bx0 + (bx1 - bx0) * k / a.size, by + bh2), bh2 / 2, bh2 / 2, p) }
            if (full) tick(c, r.centerX(), r.top + ch * .6f, minOf(cw, ch) * .14f, green)
            hits.add(Hit(r) { day = d; mode = 0; auto = false })
        }
    }
}
