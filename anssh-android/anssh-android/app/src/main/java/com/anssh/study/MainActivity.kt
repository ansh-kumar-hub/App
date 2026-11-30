package com.anssh.study
import android.app.Activity
import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.*

class MainActivity : Activity() {
    private var day = Data.todayDay()
    private lateinit var box: LinearLayout
    private lateinit var title: TextView

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun tv(s: String, sz: Float, col: Int = Color.WHITE) = TextView(this).apply { text = s; textSize = sz; setTextColor(col) }
    private fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; setOnClickListener { f() } }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val sv = ScrollView(this); sv.setBackgroundColor(0xFF1D0F3D.toInt())
        val root = LinearLayout(this); root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(16), dp(36), dp(16), dp(24)); sv.addView(root)
        root.addView(tv("ANSSH MASTER STUDY CALENDAR", 20f))
        root.addView(btn("Set as live wallpaper (home screen)") { setWall() })
        root.addView(tv("In the system screen choose Home screen (or Home and lock). Then your tasks show on the home screen: tap a box to tick it, tap MONTH for the whole month.", 13f, 0xFFC9B3FF.toInt()))
        val row = LinearLayout(this); row.orientation = LinearLayout.HORIZONTAL
        row.addView(btn("<") { if (day > 1) day--; show() })
        row.addView(btn(">") { if (day < 32) day++; show() })
        row.addView(btn("TODAY") { day = Data.todayDay(); show() })
        row.addView(btn("RESET") {
            AlertDialog.Builder(this).setMessage("Clear all ticks?")
                .setPositiveButton("Clear") { _, _ -> Store.clear(this); show() }
                .setNegativeButton("Cancel", null).show()
        })
        root.addView(row)
        title = tv("", 18f); root.addView(title)
        box = LinearLayout(this); box.orientation = LinearLayout.VERTICAL; root.addView(box)
        setContentView(sv); show()
    }

    private fun show() {
        title.text = if (day <= 31) "December $day, 2026" else "January 2027"
        box.removeAllViews()
        for (s in Data.tasks(day)) {
            if (s.title.isNotEmpty()) box.addView(tv(s.title, 12f, 0xFFC9B3FF.toInt()))
            for (it in s.items) {
                val k = it.second
                box.addView(CheckBox(this).apply {
                    text = it.first; setTextColor(Color.WHITE); isChecked = Store.on(this@MainActivity, k)
                    setOnCheckedChangeListener { _, v -> Store.set(this@MainActivity, k, v) }
                })
            }
        }
    }

    private fun setWall() {
        try {
            startActivity(Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(this, WallService::class.java)))
        } catch (e: Exception) {
            try { startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }
            catch (e2: Exception) { Toast.makeText(this, "Open Settings > Wallpaper > Live wallpapers and pick ANSSH", Toast.LENGTH_LONG).show() }
        }
    }
}
