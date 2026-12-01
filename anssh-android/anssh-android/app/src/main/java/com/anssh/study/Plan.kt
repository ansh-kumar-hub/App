package com.anssh.study
import java.util.Calendar
import java.util.Locale

class Slot(val start: Int, val end: Int, val name: String, val kind: Int)   // kind: 0 study, 1 break, 2 mock test
class Now(val cur: Slot?, val next: Slot, val minsLeft: Int, val frac: Float, val untilNext: Int, val t: Int)

object Plan {
    // minutes from midnight; times after midnight continue past 1440
    val slots = listOf(
        Slot(600, 660, "Chemistry Solving", 0),
        Slot(660, 780, "Maths Solving", 0),
        Slot(780, 870, "Physics Solving", 0),
        Slot(870, 900, "Break", 1),
        Slot(900, 1080, "Paper (Mock Test)", 2),
        Slot(1080, 1140, "Break", 1),
        Slot(1140, 1230, "Physics Solving", 0),
        Slot(1230, 1290, "NCERT", 0),
        Slot(1290, 1320, "Break", 1),
        Slot(1320, 1410, "Maths Solving", 0),
        Slot(1410, 1470, "IOC Formula", 0),
        Slot(1470, 1530, "OC Formula", 0),
        Slot(1530, 1590, "Maths Formula / Physical", 0),
        Slot(1590, 1650, "Physics Formula", 0)
    )

    fun now(): Now {
        val c = Calendar.getInstance()
        val m = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        val t = if (m < 600) m + 1440 else m
        val i = slots.indexOfFirst { t >= it.start && t < it.end }
        if (i >= 0) {
            val s = slots[i]
            val nx = if (i + 1 < slots.size) slots[i + 1] else slots[0]
            return Now(s, nx, s.end - t, (t - s.start).toFloat() / (s.end - s.start), 0, t)
        }
        return Now(null, slots[0], 0, 0f, 600 - m, t)
    }

    fun fmt(m: Int): String {
        val h = (m / 60) % 24; val mm = m % 60
        val h12 = if (h % 12 == 0) 12 else h % 12
        return String.format(Locale.US, "%d:%02d %s", h12, mm, if (h < 12) "AM" else "PM")
    }

    fun dur(m: Int): String = if (m >= 60) (if (m % 60 == 0) "${m / 60} h" else "${m / 60} h ${m % 60} min") else "$m min"
}
