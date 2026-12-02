package com.anssh.study
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaPlayer
import android.view.MotionEvent
import android.view.View
import java.util.Calendar
import java.util.Locale

// Looping focus sounds (rain, ocean, space)
object Ambient {
    private var mp: MediaPlayer? = null
    var cur: String? = null
    fun toggle(ctx: Context, name: String) { if (cur == name) stop() else start(ctx, name) }
    fun start(ctx: Context, name: String) {
        stop()
        val id = ctx.resources.getIdentifier(name, "raw", ctx.packageName); if (id == 0) return
        try {
            val m = MediaPlayer.create(ctx.applicationContext, id) ?: return
            m.isLooping = true; m.start(); mp = m; cur = name
        } catch (e: Exception) { }
    }
    fun stop() {
        try { mp?.stop(); mp?.release() } catch (e: Exception) { }
        mp = null; cur = null
    }
}

// Animated focus screen: live countdown, rotating rings, floating ALPHA
class FocusView(ctx: Context) : View(ctx) {
    private val r = Renderer(ctx)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tickR = Runnable { invalidate() }
    private val hits = ArrayList<Hit>()
    private val lav = 0xFFC9B3FF.toInt()
    private val cyan = 0xFF4DE8FF.toInt()

    override fun onAttachedToWindow() { super.onAttachedToWindow(); Plan.load(context) }
    override fun onDetachedFromWindow() { removeCallbacks(tickR); super.onDetachedFromWindow() }

    private fun txt(c: Canvas, s: String, x: Float, y: Float, sz: Float, col: Int, bold: Boolean, al: Paint.Align, ls: Float = 0f) {
        p.style = Paint.Style.FILL; p.shader = null; p.textSize = sz; p.color = col
        p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.create("sans-serif-light", Typeface.NORMAL)
        p.textAlign = al; p.letterSpacing = ls; c.drawText(s, x, y, p); p.letterSpacing = 0f
    }

    private fun fit(s: String, sz: Float, mw: Float, bold: Boolean): Float {
        var z = sz
        p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        while (z > 8f) { p.textSize = z; if (p.measureText(s) <= mw) break; z *= .95f }
        return z
    }

    override fun onDraw(c: Canvas) {
        val W = width.toFloat(); val H = height.toFloat(); val u = minOf(W, H); val land = W >= H
        hits.clear()
        c.drawColor(0xFF0B0720.toInt()); r.background(c, W, H)
        val nw = Plan.now(); val cur = nw.cur; val tm = System.currentTimeMillis()
        val sec = Calendar.getInstance().get(Calendar.SECOND)
        val left = maxOf(0, (if (cur != null) nw.minsLeft else nw.untilNext) * 60 - sec)
        val total = if (cur != null) (cur.end - cur.start) * 60 else 1
        val frac = if (cur != null) 1f - left.toFloat() / total else 0f
        val mood = if (cur == null) 3 else if (cur.kind == 1) 1 else if (cur.kind == 2) 2 else 0
        val S = if (land) minOf(H * .55f, W * .36f) else minOf(W * .55f, H * .3f)
        val cx = if (land) W * .27f else W / 2; val cy = if (land) H * .48f else H * .27f
        // rotating hologram rings
        for (i in 0..2) {
            val rad = S * (.58 + .09 * i).toFloat()
            p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = u * .004f; p.strokeCap = Paint.Cap.ROUND
            p.color = (if (i == 1) lav else cyan) and 0x77FFFFFF
            val rot = ((tm / (28.0 + 22 * i)) % 360).toFloat() * (if (i % 2 == 0) 1f else -1f)
            for (k in 0..3) c.drawArc(RectF(cx - rad, cy - rad, cx + rad, cy + rad), rot + k * 90f, 52f, false, p)
        }
        // progress ring of the current task
        val pr = S * .53f; val box = RectF(cx - pr, cy - pr, cx + pr, cy + pr)
        p.strokeWidth = u * .012f; p.color = 0x26FFFFFF; c.drawArc(box, 0f, 360f, false, p)
        if (frac > 0f) { p.color = cyan; c.drawArc(box, -90f, 360f * frac, false, p) }
        p.strokeCap = Paint.Cap.BUTT; p.style = Paint.Style.FILL
        r.alpha(c, cx - S / 2, cy - S / 2, S, mood)
        // text block
        val tx = if (land) W * .52f else W / 2; val al = if (land) Paint.Align.LEFT else Paint.Align.CENTER
        val aw = if (land) W * .44f else W * .88f
        val ys = if (land) floatArrayOf(.17f, .30f, .52f, .58f, .66f, .75f, .84f) else floatArrayOf(.52f, .58f, .69f, .73f, .78f, .84f, .91f)
        txt(c, "FOCUS MODE", tx, H * ys[0], u * .022f, cyan, true, al, .2f)
        val name = cur?.name ?: "No task right now"
        txt(c, name, tx, H * ys[1], fit(name, u * .075f, aw, true), 0xFFFFFFFF.toInt(), true, al)
        val cs = String.format(Locale.US, "%02d:%02d:%02d", left / 3600, (left % 3600) / 60, left % 60)
        txt(c, cs, tx, H * ys[2], minOf(u * .17f, aw / 4.6f), 0xFFFFFFFF.toInt(), false, al)
        txt(c, if (cur != null) "TIME LEFT IN THIS TASK" else "NEXT TASK STARTS IN", tx, H * ys[3], u * .02f, lav, true, al, .16f)
        val rng = if (cur != null) Plan.fmt(cur.start) + " - " + Plan.fmt(cur.end) else nw.next.name + " at " + Plan.fmt(nw.next.start)
        txt(c, rng, tx, H * ys[4], fit(rng, u * .03f, aw, false), lav, false, al)
        val all = Data.tasks(Data.todayDay()).flatMap { it.items }
        val pct = if (all.isEmpty()) 0 else all.count { Store.on(context, it.second) } * 100 / all.size
        val msg = if (pct == 0) "ALPHA: Let's begin. One task at a time." else if (pct < 50) "ALPHA: Good start - $pct% done. Keep going." else if (pct < 100) "ALPHA: $pct% done. Finish strong!" else "ALPHA: All tasks done. Rest well!"
        txt(c, msg, tx, H * ys[5], fit(msg, u * .028f, aw, false), 0xFFFFFFFF.toInt(), false, al)
        // buttons
        val labels = listOf("RAIN", "OCEAN", "SPACE", "SPEAK")
        val bh = u * .06f; val ts = u * .025f
        p.textSize = ts; p.typeface = Typeface.DEFAULT_BOLD
        val ws = labels.map { p.measureText(it) + u * .05f }
        val totalW = ws.sum() + u * .015f * (labels.size - 1)
        var bx = if (land) tx else (W - totalW) / 2
        for ((i, l) in labels.withIndex()) {
            val rc = RectF(bx, H * ys[6] - bh * .5f, bx + ws[i], H * ys[6] + bh * .5f)
            val act = Ambient.cur != null && Ambient.cur == l.lowercase()
            p.style = Paint.Style.FILL; p.shader = null; p.color = if (act) 0x88B9A2FF.toInt() else 0x33FFFFFF
            c.drawRoundRect(rc, bh / 2, bh / 2, p)
            txt(c, l, rc.centerX(), rc.centerY() + ts * .36f, ts, 0xFFFFFFFF.toInt(), true, Paint.Align.CENTER, .08f)
            hits.add(Hit(rc) {
                if (l == "SPEAK") {
                    val n = Plan.now(); val cu = n.cur
                    Voice.say(context, if (cu != null) "Alpha here. " + cu.name + " is on. " + Plan.dur(n.minsLeft) + " left." else "Alpha here. Next task starts in " + Plan.dur(n.untilNext) + ".")
                } else Ambient.toggle(context, l.lowercase())
            })
            bx += ws[i] + u * .015f
        }
        removeCallbacks(tickR); postDelayed(tickR, 33L)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_UP) {
            for (h in hits.reversed()) if (h.r.contains(e.x, e.y)) { h.fn(); invalidate(); break }
        }
        return true
    }
}
