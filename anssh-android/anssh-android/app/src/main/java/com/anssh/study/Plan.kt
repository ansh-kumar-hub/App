package com.anssh.study
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

class Raw(var name: String, var start: Int, var end: Int)   // clock minutes 0..1439
class Slot(val start: Int, val end: Int, val name: String, val kind: Int)   // kind: 0 study, 1 break, 2 mock test
class Now(val cur: Slot?, val next: Slot, val minsLeft: Int, val frac: Float, val untilNext: Int, val t: Int)

object Plan {
    private val def = listOf(
        Raw("Chemistry Solving", 600, 660), Raw("Maths Solving", 660, 780), Raw("Physics Solving", 780, 870),
        Raw("Break", 870, 900), Raw("Paper (Mock Test)", 900, 1080), Raw("Break", 1080, 1140),
        Raw("Physics Solving", 1140, 1230), Raw("NCERT", 1230, 1290), Raw("Break", 1290, 1320),
        Raw("Maths Solving", 1320, 1410), Raw("IOC Formula", 1410, 30), Raw("OC Formula", 30, 90),
        Raw("Maths Formula / Physical", 90, 150), Raw("Physics Formula", 150, 210)
    )

    fun defaults(): MutableList<Raw> = def.map { Raw(it.name, it.start, it.end) }.toMutableList()

    var raw: MutableList<Raw> = defaults()
    var slots: List<Slot> = build(raw)

    fun kindOf(n: String): Int {
        val l = n.lowercase()
        return if (l.contains("break")) 1 else if (l.contains("paper") || l.contains("mock")) 2 else 0
    }

    // turns clock times into one continuous day that starts at the first task
    fun build(r: List<Raw>): List<Slot> {
        val src = if (r.isEmpty()) defaults() else r
        val out = ArrayList<Slot>(); var prevEnd = src[0].start
        for (x in src) {
            var s = x.start; while (s < prevEnd) s += 1440
            var e = x.end; while (e <= s) e += 1440
            out.add(Slot(s, e, x.name, kindOf(x.name))); prevEnd = e
        }
        return out
    }

    fun load(c: Context) {
        val js = Store.routine(c)
        raw = try {
            if (js == null) defaults() else {
                val a = JSONArray(js); val l = ArrayList<Raw>()
                for (i in 0 until a.length()) { val o = a.getJSONObject(i); l.add(Raw(o.getString("n"), o.getInt("s"), o.getInt("e"))) }
                if (l.isEmpty()) defaults() else l
            }
        } catch (e: Exception) { defaults() }
        slots = build(raw)
    }

    fun save(c: Context, list: List<Raw>) {
        val a = JSONArray()
        for (x in list) a.put(JSONObject().put("n", x.name).put("s", x.start).put("e", x.end))
        Store.setRoutine(c, a.toString()); load(c)
    }

    fun reset(c: Context) { Store.setRoutine(c, null); load(c) }

    fun now(): Now {
        val sl = slots; val c = Calendar.getInstance()
        var t = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        val anchor = sl[0].start
        while (t < anchor) t += 1440
        val i = sl.indexOfFirst { t >= it.start && t < it.end }
        if (i >= 0) {
            val s = sl[i]; val nx = if (i + 1 < sl.size) sl[i + 1] else sl[0]
            return Now(s, nx, s.end - t, (t - s.start).toFloat() / (s.end - s.start), 0, t)
        }
        val nx = sl.firstOrNull { it.start > t }
        return Now(null, nx ?: sl[0], 0, 0f, if (nx != null) nx.start - t else anchor + 1440 - t, t)
    }

    fun fmt(m: Int): String {
        val mm0 = ((m % 1440) + 1440) % 1440
        val h = mm0 / 60; val mm = mm0 % 60
        val h12 = if (h % 12 == 0) 12 else h % 12
        return String.format(Locale.US, "%d:%02d %s", h12, mm, if (h < 12) "AM" else "PM")
    }

    fun dur(m: Int): String = if (m >= 60) (if (m % 60 == 0) "${m / 60} h" else "${m / 60} h ${m % 60} min") else "$m min"
}
