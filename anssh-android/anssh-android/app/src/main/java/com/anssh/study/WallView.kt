package com.anssh.study
import android.content.Context
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.View

// The same renderer as the live wallpaper, running inside the app and fully tappable
class WallView(ctx: Context) : View(ctx) {
    private val r = Renderer(ctx)
    private val tickR = Runnable { invalidate() }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (r.auto) r.day = Data.todayDay()
    }

    override fun onDetachedFromWindow() { removeCallbacks(tickR); super.onDetachedFromWindow() }

    override fun onDraw(c: Canvas) {
        c.drawColor(0xFF0B0720.toInt())
        r.draw(c, width.toFloat(), height.toFloat())
        removeCallbacks(tickR)
        postDelayed(tickR, if (Store.flag(context, "anim", true)) 100L else 60000L - System.currentTimeMillis() % 60000L + 50L)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_UP) { if (r.tap(e.x, e.y)) invalidate() }
        return true
    }
}
