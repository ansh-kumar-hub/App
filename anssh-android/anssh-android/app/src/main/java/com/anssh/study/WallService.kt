package com.anssh.study
import android.content.res.Resources
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder

class WallService : WallpaperService() {
    override fun onCreateEngine(): Engine = E()

    inner class E : Engine() {
        private val r = Renderer(this@WallService)
        private val hd = Handler(Looper.getMainLooper())
        private var w = 0
        private var h = 0
        private var lastT = 0L
        private val clockTick = object : Runnable {
            override fun run() {
                if (r.auto) r.day = Data.todayDay()
                draw(); schedule()
            }
        }

        private val animTick = object : Runnable {
            override fun run() {
                if (Store.flag(this@WallService, "anim", true)) { draw(); hd.postDelayed(this, 125L) }
            }
        }

        private fun schedule() {
            hd.removeCallbacks(clockTick)
            hd.postDelayed(clockTick, 60000L - System.currentTimeMillis() % 60000L + 50L)
        }

        override fun onCreate(sh: SurfaceHolder) { super.onCreate(sh); setTouchEventsEnabled(true) }

        override fun onDestroy() { hd.removeCallbacks(clockTick); hd.removeCallbacks(animTick); super.onDestroy() }

        override fun onSurfaceChanged(sh: SurfaceHolder, f: Int, width: Int, height: Int) {
            super.onSurfaceChanged(sh, f, width, height); w = width; h = height; draw()
        }

        override fun onVisibilityChanged(v: Boolean) {
            hd.removeCallbacks(clockTick); hd.removeCallbacks(animTick)
            if (v) { if (r.auto) r.day = Data.todayDay(); draw(); schedule(); hd.postDelayed(animTick, 125L) }
        }

        override fun onTouchEvent(e: MotionEvent) { if (e.action == MotionEvent.ACTION_UP) tap(e.x, e.y) }

        override fun onCommand(a: String?, x: Int, y: Int, z: Int, extras: Bundle?, res: Boolean): Bundle? {
            if (a == "android.wallpaper.tap") tap(x.toFloat(), y.toFloat())
            return null
        }

        private fun frame(): FloatArray {
            val dm = Resources.getSystem().displayMetrics
            val sw = minOf(w, dm.widthPixels).toFloat(); val sh = minOf(h, dm.heightPixels).toFloat()
            return floatArrayOf(sw, sh, (w - sw) / 2f, (h - sh) / 2f)
        }

        private fun tap(x: Float, y: Float) {
            val t = SystemClock.uptimeMillis(); if (t - lastT < 400) return
            val f = frame()
            if (r.tap(x - f[2], y - f[3])) { lastT = t; draw() }
        }

        private fun draw() {
            if (w == 0) return
            val holder = surfaceHolder; val c = holder.lockCanvas() ?: return
            try {
                c.drawColor(0xFF0B0720.toInt()); val f = frame()
                c.translate(f[2], f[3]); r.draw(c, f[0], f[1])
            } finally { holder.unlockCanvasAndPost(c) }
        }
    }
}
