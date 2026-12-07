package com.anssh.study
import android.app.*
import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import java.text.SimpleDateFormat
import java.util.*

class App : Application() {
    override fun onCreate() { super.onCreate(); Data.app = this }
}

object Events {
    private val f get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    fun all(c: Context) = Store.str(c, "events", "").split("\n").filter { it.contains("|") }.sorted()
    fun save(c: Context, l: List<String>) = Store.setStr(c, "events", l.joinToString("\n"))
    fun left(s: String): Int {
        val t = f.parse(f.format(Date()))!!.time
        return Math.round((f.parse(s.substringBefore("|"))!!.time - t) / 86400000.0).toInt()
    }
    // pick a date, then ask for the occasion name
    fun edit(a: Activity, old: String?, done: () -> Unit) {
        val cal = Calendar.getInstance()
        if (old != null) cal.time = f.parse(old.substringBefore("|"))!!
        DatePickerDialog(a, { _, y, m, d ->
            val date = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
            val e = EditText(a); e.hint = "Occasion name"; e.setSingleLine(true)
            e.setText(old?.substringAfter("|") ?: "")
            AlertDialog.Builder(a).setTitle("Name this day").setView(e)
                .setPositiveButton("Save") { _, _ ->
                    val l = all(a).toMutableList(); l.remove(old)
                    l.add(date + "|" + e.text.toString().trim().ifBlank { "My target" })
                    save(a, l); done()
                }.setNegativeButton("Cancel", null).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }
}

fun editTasks(a: Activity, day: Int, done: () -> Unit) {
    val e = EditText(a); e.minLines = 8
    e.setText(Data.tasks(day).let { secs ->
        var title = ""
        secs.flatMap { s -> if (s.title.isNotEmpty()) title = s.title; s.items.map { "$title: ${it.first}" } }.joinToString("\n")
    })
    AlertDialog.Builder(a).setTitle("One target per line  (SECTION: target)").setView(e)
        .setPositiveButton("Save") { _, _ -> Data.save(day, e.text.toString()); done() }
        .setNeutralButton("Restore default") { _, _ -> Data.save(day, null); done() }
        .setNegativeButton("Cancel", null).show()
}

// drag a section to move it; SMALLER / BIGGER resize the selected one
class LayoutView(ctx: Context) : View(ctx) {
    private val r = Renderer(ctx)
    private var sel = ""
    private var lx = 0f
    private var ly = 0f
    private val p = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 5f }
    private fun key(k: String) = "l_${k}_${sel}_" + (if (width >= height) "L" else "P")
    private fun add(k: String, v: Int, d: Int, lo: Int, hi: Int) =
        Store.setNum(context, key(k), (Store.num(context, key(k), d) + v).coerceIn(lo, hi))

    override fun onDraw(c: Canvas) {
        r.draw(c, width.toFloat(), height.toFloat())
        for ((id, b) in r.boxes) { p.color = if (id == sel) Color.YELLOW else 0x66FFFFFF; c.drawRect(b, p) }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action == MotionEvent.ACTION_DOWN) sel = r.boxes.entries.lastOrNull { it.value.contains(e.x, e.y) }?.key ?: ""
        else if (e.action == MotionEvent.ACTION_MOVE && sel.isNotEmpty()) {
            val dx = ((e.x - lx) * 1000 / width).toInt(); val dy = ((e.y - ly) * 1000 / height).toInt()
            if (dx == 0 && dy == 0) return true
            add("x", dx, 0, -900, 900); add("y", dy, 0, -900, 900)
        }
        lx = e.x; ly = e.y; invalidate(); return true
    }

    fun resize(v: Int) { if (sel.isNotEmpty()) { add("s", v, 100, 40, 180); invalidate() } }
    fun reset() { Store.resetLayout(context); invalidate() }
}
