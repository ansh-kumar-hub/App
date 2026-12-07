package com.anssh.study
import android.content.Context
import java.util.Calendar

data class Sec(val title: String, val items: List<Pair<String, String>>, val col: Int)

object Data {
    val chem = listOf("Chemical Bonding and Molecular Structure","Coordination Compounds","p-Block Elements","Chemical Thermodynamics","Equilibrium, chemical and ionic","Redox Reactions and Electrochemistry","GOC","Organic Compounds Containing Oxygen","Organic Compounds Containing Halogens","Some Basic Concepts in Chemistry (Mole Concept)","Chemical Kinetics","Classification of Elements and Periodicity","d- and f-Block Elements","Organic Compounds Containing Nitrogen","Hydrocarbons","Solutions","Atomic Structure","Purification and Characterisation of Organic Compounds","Biomolecules","Principles Related to Practical Chemistry")
    val maths = listOf("Vector Algebra & 3-D Geometry","Matrices and Determinants","Sequences and Series","Functions","Integration","Differential Equations","Area Under Curve","Permutation & Combination","Probability","Quadratic Equations","Binomial Theorem","Complex Numbers","Straight Lines and Circles","Conic Sections","LCD and AOD","Trigonometry and ITF","Basic Math, Relations and Statistics")
    val fr = listOf("IOC Formula Revision","Physical Chemistry Formula Revision","OC Formula Revision","Maths Formula Revision","Physics Formula Revision")
    val qs = listOf("Maths: 30 questions","Chemistry: 40 questions","Physics: 75 questions")
    val qft = mapOf(6 to 2, 13 to 3, 17 to 4, 20 to 5, 24 to 6, 27 to 7, 31 to 8)
    val eg = mapOf(5 to 2, 12 to 3, 15 to 4, 19 to 5, 23 to 6, 26 to 7, 30 to 8)
    val paper = mapOf(1 to 1, 2 to 2, 3 to 3, 4 to 4, 7 to 5, 8 to 6, 9 to 7, 10 to 8, 11 to 9, 14 to 10, 16 to 11, 18 to 12, 21 to 13, 22 to 14, 25 to 15, 28 to 16, 29 to 17)
    val jan: List<Pair<Int, String>> = (
        mapOf(3 to 9, 6 to 10, 8 to 11, 10 to 12, 12 to 13, 14 to 14, 15 to 15).map { it.key to "QFT ${it.value}" } +
        mapOf(4 to 9, 9 to 10, 13 to 11, 16 to 12, 17 to 13, 18 to 14, 19 to 15).map { it.key to "ExamGOAL Test ${it.value}" } +
        listOf(1 to "Paper 18", 2 to "Paper 19")
    ).sortedBy { it.first }

    // Day 1..31 = December 2026, day 32 = January 2027 extension
    var app: Context? = null

    // text == null restores the built-in plan for that day
    fun save(d: Int, text: String?) { app?.let { Store.setStr(it, "tasks_$d", text ?: "") } }

    fun tasks(d: Int): List<Sec> {
        val base = builtIn(d)
        val txt = app?.let { Store.str(it, "tasks_$d", "") } ?: ""
        if (txt.isBlank()) return base
        val old = base.flatMap { it.items }.toMap()   // unchanged targets keep their ticks
        val m = LinkedHashMap<String, ArrayList<Pair<String, String>>>()
        for (line in txt.lines().filter { it.isNotBlank() }) {
            val i = line.indexOf(": ")
            val title = if (i > 0 && line.substring(0, i) == line.substring(0, i).uppercase()) line.substring(0, i) else "MY TARGETS"
            val name = if (title == "MY TARGETS") line.removePrefix("MY TARGETS: ").trim() else line.substring(i + 2).trim()
            m.getOrPut(title) { ArrayList() }.add(Pair(name, old[name] ?: "${d}x${name.hashCode()}"))
        }
        return m.entries.mapIndexed { i, e -> Sec(e.key, e.value, i % 2) }
    }

    private fun builtIn(d: Int): List<Sec> {
        if (d == 32) {
            val l = jan.map { Pair("${it.first} Jan: ${it.second}", "j${it.first}") }
            val h = (l.size + 1) / 2
            return listOf(Sec("JANUARY 2027 - TESTS AND PAPERS", l.take(h), 0), Sec("", l.drop(h), 1))
        }
        val s = ArrayList<Sec>()
        if (d <= 20) s.add(Sec("CHEMISTRY", listOf(Pair(chem[d - 1], "${d}c")), 0))
        if (d <= 17) s.add(Sec("MATHEMATICS", listOf(Pair(maths[d - 1], "${d}m")), 0))
        paper[d]?.let { s.add(Sec("PAPER", listOf(Pair("Paper $it", "${d}p")), 0)) }
        qft[d]?.let { s.add(Sec("TEST", listOf(Pair("QFT $it", "${d}t")), 0)) }
        eg[d]?.let { s.add(Sec("TEST", listOf(Pair("ExamGOAL Test $it", "${d}t")), 0)) }
        s.add(Sec("DAILY QUESTIONS", qs.mapIndexed { i, q -> Pair(q, "${d}q$i") }, 0))
        s.add(Sec("DAILY FORMULA REVISION", fr.mapIndexed { i, f -> Pair(f, "${d}f$i") }, 1))
        return s
    }

    fun todayDay(): Int {
        val c = Calendar.getInstance()
        val y = c.get(Calendar.YEAR); val m = c.get(Calendar.MONTH)
        return if (y == 2026 && m == 11) c.get(Calendar.DAY_OF_MONTH)
        else if (y > 2026 || (y == 2026 && m > 11)) 32 else 1
    }
}
