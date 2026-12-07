package com.anssh.study
import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private lateinit var frame: FrameLayout
    private lateinit var tabs: List<TextView>
    private var day = Data.todayDay()
    private var work = ArrayList<Raw>()

    private val bgc = 0xFF0B0720.toInt()
    private val lav = 0xFFC9B3FF.toInt()
    private val cyan = 0xFF4DE8FF.toInt()
    private val pink = 0xFFFF8FB8.toInt()
    private val blue = 0xFF7FB2FF.toInt()
    private val green = 0xFF7DE3A0.toInt()
    private val violet = 0xFFB9A2FF.toInt()
    private val amber = 0xFFFFC66B.toInt()
    private val red = 0xFFFF6B6B.toInt()
    private val teal = 0xFF5EE0D0.toInt()
    private val pastel = intArrayOf(0xFFFF9EC4.toInt(), 0xFF8EC5FF.toInt(), 0xFF9BE8A8.toInt(), 0xFFFFD98A.toInt(), 0xFFC6A8FF.toInt())

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun lp(w: Int, h: Int) = LinearLayout.LayoutParams(w, h)

    private fun shape(col: Int, r: Float, stroke: Int = 0, sw: Int = 1): GradientDrawable {
        val g = GradientDrawable(); g.setColor(col); g.cornerRadius = r * resources.displayMetrics.density
        if (stroke != 0) g.setStroke(dp(sw), stroke)
        return g
    }

    private fun label(s: String, sz: Float, col: Int = Color.WHITE, bold: Boolean = false): TextView {
        val t = TextView(this); t.text = s; t.textSize = sz; t.setTextColor(col)
        if (bold) t.typeface = Typeface.DEFAULT_BOLD
        return t
    }

    private fun chip(s: String, f: () -> Unit): TextView {
        val t = label(s, 12f, Color.WHITE, true)
        t.gravity = Gravity.CENTER; t.setPadding(dp(14), dp(9), dp(14), dp(9))
        t.background = shape(0x33FFFFFF, 20f, 0x44FFFFFF)
        t.setOnClickListener { f() }
        return t
    }

    private fun acc(s: Sec, i: Int, lab: String): Int = when {
        s.title == "CHEMISTRY" -> if (day <= 9) pink else if (day <= 17) blue else green
        s.title == "MATHEMATICS" -> violet
        s.title == "PAPER" -> amber
        s.title == "TEST" -> if (lab.startsWith("QFT")) blue else red
        s.title == "DAILY QUESTIONS" -> teal
        s.title == "DAILY FORMULA REVISION" -> pastel[i % 5]
        lab.contains("QFT") -> blue
        lab.contains("ExamGOAL") -> red
        else -> amber
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = bgc; window.navigationBarColor = bgc
        val root = LinearLayout(this); root.orientation = LinearLayout.VERTICAL; root.setBackgroundColor(bgc)
        frame = FrameLayout(this)
        val flp = lp(-1, 0); flp.weight = 1f
        root.addView(frame, flp)
        val bar = LinearLayout(this); bar.orientation = LinearLayout.HORIZONTAL
        bar.setBackgroundColor(0xFF140C2E.toInt()); bar.setPadding(dp(6), dp(6), dp(6), dp(6))
        val names = listOf("HOME", "TASKS", "FOCUS", "ROUTINE", "INSIGHTS", "SETTINGS")
        tabs = names.mapIndexed { i, n ->
            val t = label(n, 9.5f, lav, true)
            t.gravity = Gravity.CENTER; t.setPadding(0, dp(12), 0, dp(12))
            t.setOnClickListener { select(i) }
            t
        }
        for (t in tabs) { val l = lp(0, -2); l.weight = 1f; bar.addView(t, l) }
        root.addView(bar, lp(-1, -2))
        setContentView(root)
        Reminders.channel(this); Reminders.schedule(this)
        select(0)
    }

    private fun select(i: Int) {
        for ((k, t) in tabs.withIndex()) {
            if (k == i) { t.background = shape(0x44B9A2FF, 14f); t.setTextColor(Color.WHITE) }
            else { t.background = null; t.setTextColor(lav) }
        }
        frame.removeAllViews()
        when (i) {
            0 -> frame.addView(WallView(this))
            1 -> frame.addView(tasksView())
            2 -> frame.addView(FocusView(this))
            3 -> frame.addView(routineView())
            4 -> frame.addView(StatsView(this))
            else -> frame.addView(settingsView())
        }
    }

    private fun cheer() {
        val all = Data.tasks(day).flatMap { it.items }
        val full = all.all { Store.on(this, it.second) }
        Sfx.play(this, if (full) "fanfare" else "pop")
        Alpha.onTick(this, full)
    }

    // ---------- checklist screen ----------
    private fun tasksView(): View {
        val sv = ScrollView(this); val col = LinearLayout(this); col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(14), dp(14), dp(14), dp(24)); sv.addView(col)
        val secs = Data.tasks(day); val all = secs.flatMap { it.items }
        col.addView(label(if (day <= 31) "December $day, 2026" else "January 2027", 22f, Color.WHITE, true))
        val cnt = label("", 12f, lav)
        val pb = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        pb.max = all.size; pb.progressTintList = ColorStateList.valueOf(cyan)
        fun refresh() {
            val d = all.count { Store.on(this, it.second) }
            pb.progress = d; cnt.text = "$d / ${all.size} done"
        }
        col.addView(pb, lp(-1, dp(10))); col.addView(cnt)
        val nav = LinearLayout(this); nav.orientation = LinearLayout.HORIZONTAL; nav.setPadding(0, dp(10), 0, dp(10))
        val gap = lp(-2, -2); gap.rightMargin = dp(8)
        nav.addView(chip("<") { if (day > 1) { day--; select(1) } }, gap)
        val g2 = lp(-2, -2); g2.rightMargin = dp(8)
        nav.addView(chip(">") { if (day < 32) { day++; select(1) } }, g2)
        nav.addView(chip("TODAY") { day = Data.todayDay(); select(1) }, lp(-2, -2).apply { rightMargin = dp(8) })
        nav.addView(chip("EDIT TARGETS") { editTasks(this, day) { select(1) } }, lp(-2, -2))
        col.addView(nav)
        for (s in secs) {
            val card = LinearLayout(this); card.orientation = LinearLayout.VERTICAL
            card.background = shape(0x22FFFFFF, 16f, 0x33FFFFFF); card.setPadding(dp(14), dp(10), dp(14), dp(8))
            if (s.title.isNotEmpty()) card.addView(label(s.title, 11f, acc(s, 0, s.items[0].first), true))
            for ((i, item) in s.items.withIndex()) {
                val k = item.second; val a = acc(s, i, item.first)
                val cb = CheckBox(this)
                cb.text = item.first; cb.setTextColor(Color.WHITE); cb.textSize = 15f
                cb.buttonTintList = ColorStateList.valueOf(a); cb.isChecked = Store.on(this, k)
                cb.setOnCheckedChangeListener { _, v -> Store.set(this, k, v); refresh(); if (v) cheer() }
                card.addView(cb)
            }
            val l = lp(-1, -2); l.bottomMargin = dp(10)
            col.addView(card, l)
        }
        refresh()
        return sv
    }

    // ---------- routine editor ----------
    private fun routineView(): View {
        work = ArrayList(Plan.raw.map { Raw(it.name, it.start, it.end) })
        val sv = ScrollView(this); val col = LinearLayout(this); col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(14), dp(14), dp(14), dp(24)); sv.addView(col)

        fun render() {
            col.removeAllViews()
            col.addView(label("Edit routine", 22f, Color.WHITE, true))
            val hint = label("ALPHA and the wallpaper follow these times. Keep tasks in time order. A task that runs past midnight is fine: for example 11:30 PM to 12:30 AM.", 12f, lav)
            hint.setPadding(0, dp(4), 0, dp(12)); col.addView(hint)
            for ((i, x) in work.withIndex()) {
                val card = LinearLayout(this); card.orientation = LinearLayout.VERTICAL
                card.background = shape(0x22FFFFFF, 16f, 0x33FFFFFF); card.setPadding(dp(12), dp(8), dp(12), dp(10))
                val et = EditText(this); et.setText(x.name); et.setTextColor(Color.WHITE); et.setHintTextColor(lav)
                et.hint = "Task name"; et.setSingleLine(true)
                et.addTextChangedListener(object : TextWatcher {
                    override fun afterTextChanged(s: Editable?) { x.name = s?.toString() ?: "" }
                    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                })
                card.addView(et)
                val row = LinearLayout(this); row.orientation = LinearLayout.HORIZONTAL; row.setPadding(0, dp(6), 0, 0)
                fun add(t: TextView) { val l = lp(-2, -2); l.rightMargin = dp(6); row.addView(t, l) }
                add(chip("FROM " + Plan.fmt(x.start)) {
                    TimePickerDialog(this, TimePickerDialog.OnTimeSetListener { _, h, m -> x.start = h * 60 + m; render() }, x.start / 60, x.start % 60, false).show()
                })
                add(chip("TO " + Plan.fmt(x.end)) {
                    TimePickerDialog(this, TimePickerDialog.OnTimeSetListener { _, h, m -> x.end = h * 60 + m; render() }, x.end / 60, x.end % 60, false).show()
                })
                add(chip("UP") { if (i > 0) { val t = work[i]; work[i] = work[i - 1]; work[i - 1] = t; render() } })
                add(chip("DOWN") { if (i < work.size - 1) { val t = work[i]; work[i] = work[i + 1]; work[i + 1] = t; render() } })
                add(chip("DELETE") { if (work.size > 1) { work.removeAt(i); render() } else Toast.makeText(this, "Keep at least one task", Toast.LENGTH_SHORT).show() })
                val hs = HorizontalScrollView(this); hs.isHorizontalScrollBarEnabled = false; hs.addView(row)
                card.addView(hs)
                val l = lp(-1, -2); l.bottomMargin = dp(10); col.addView(card, l)
            }
            val foot = LinearLayout(this); foot.orientation = LinearLayout.HORIZONTAL
            fun fadd(t: TextView) { val l = lp(-2, -2); l.rightMargin = dp(8); foot.addView(t, l) }
            fadd(chip("+ ADD TASK") {
                val e = work.last().end
                work.add(Raw("New task", e, (e + 60) % 1440)); render()
            })
            fadd(chip("RESET DEFAULT") {
                AlertDialog.Builder(this).setMessage("Restore the original routine?")
                    .setPositiveButton("Restore") { _, _ -> Plan.reset(this); Reminders.schedule(this); work = ArrayList(Plan.raw.map { Raw(it.name, it.start, it.end) }); render() }
                    .setNegativeButton("Cancel", null).show()
            })
            fadd(chip("SAVE ROUTINE") {
                if (work.any { it.name.isBlank() }) Toast.makeText(this, "Every task needs a name", Toast.LENGTH_SHORT).show()
                else { Plan.save(this, work); Reminders.schedule(this); Toast.makeText(this, "Routine saved", Toast.LENGTH_SHORT).show() }
            })
            val fs = HorizontalScrollView(this); fs.isHorizontalScrollBarEnabled = false; fs.addView(foot)
            col.addView(fs)
        }
        render()
        return sv
    }

    // ---------- settings ----------
    private fun settingsView(): View {
        val sv = ScrollView(this); val col = LinearLayout(this); col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(14), dp(14), dp(14), dp(24)); sv.addView(col)
        col.addView(label("Settings", 22f, Color.WHITE, true))
        val wl = lp(-1, -2); wl.topMargin = dp(12); wl.bottomMargin = dp(18)
        col.addView(chip("SET AS LIVE WALLPAPER (HOME SCREEN)") { setWall() }, wl)
        fun gap() = lp(-1, -2).apply { bottomMargin = dp(8) }
        col.addView(chip("CHOOSE MY OWN WALLPAPER") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 21)
        }, gap())
        col.addView(chip("EDIT WALLPAPER LAYOUT") { layoutEditor() }, gap())
        col.addView(label("MY TARGET DAYS (tap to edit)", 11f, lav, true))
        for (e in Events.all(this)) {
            val row = LinearLayout(this)
            row.addView(chip(e.substringBefore("|") + "  " + e.substringAfter("|")) { Events.edit(this, e) { select(5) } },
                LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(chip("DELETE") { Events.save(this, Events.all(this) - e); select(5) })
            col.addView(row, gap())
        }
        col.addView(chip("+ ADD TARGET DAY") { Events.edit(this, null) { select(5) } }, gap())
        col.addView(label("THEME", 11f, lav, true))
        val row = LinearLayout(this); row.orientation = LinearLayout.HORIZONTAL; row.setPadding(0, dp(8), 0, dp(8))
        val cur = Store.num(this, "theme", 0)
        for (t in 0 until Themes.names.size) {
            val cell = LinearLayout(this); cell.orientation = LinearLayout.VERTICAL; cell.gravity = Gravity.CENTER_HORIZONTAL
            val iv = ImageView(this); iv.scaleType = ImageView.ScaleType.CENTER_CROP; iv.setImageBitmap(Themes.thumb(this, t))
            val box = FrameLayout(this); box.setPadding(dp(3), dp(3), dp(3), dp(3))
            box.background = if (t == cur) shape(0x00000000, 12f, cyan, 3) else shape(0x00000000, 12f, 0x33FFFFFF, 1)
            box.addView(iv, FrameLayout.LayoutParams(dp(130), dp(82)))
            cell.addView(box); cell.addView(label(Themes.names[t], 11f, if (t == cur) Color.WHITE else lav))
            cell.setOnClickListener {
                Store.setNum(this, "theme", t)
                Toast.makeText(this, Themes.names[t] + " applied", Toast.LENGTH_SHORT).show(); select(5)
            }
            val l = lp(-2, -2); l.rightMargin = dp(10); row.addView(cell, l)
        }
        val hs = HorizontalScrollView(this); hs.isHorizontalScrollBarEnabled = false; hs.addView(row); col.addView(hs)
        val nl = label("YOUR NAME (ALPHA uses it when he talks)", 11f, lav, true); nl.setPadding(0, dp(14), 0, dp(4)); col.addView(nl)
        val ne = EditText(this); ne.setText(Alpha.name(this)); ne.setTextColor(Color.WHITE); ne.setSingleLine(true)
        ne.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { Store.setStr(this@MainActivity, "name", (s?.toString() ?: "").ifBlank { "Ansh" }) }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        col.addView(ne)
        val sp = label("ALERTS AND SOUND", 11f, lav, true); sp.setPadding(0, dp(14), 0, dp(4)); col.addView(sp)
        val rem = Switch(this); rem.text = "ALPHA reminder when each task starts"; rem.setTextColor(Color.WHITE)
        rem.isChecked = Store.flag(this, "remind", false)
        rem.setOnCheckedChangeListener { _, v ->
            Store.setFlag(this, "remind", v)
            if (v && Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
                requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 11)
            Reminders.channel(this); Reminders.schedule(this)
        }
        col.addView(rem, lp(-1, dp(52)))
        val snd = Switch(this); snd.text = "Tick sounds and celebration"; snd.setTextColor(Color.WHITE)
        snd.isChecked = Store.flag(this, "sound", true)
        snd.setOnCheckedChangeListener { _, v -> Store.setFlag(this, "sound", v) }
        col.addView(snd, lp(-1, dp(52)))
        val an = Switch(this); an.text = "Live animation (ALPHA and particles) - uses more battery"; an.setTextColor(Color.WHITE)
        an.isChecked = Store.flag(this, "anim", true)
        an.setOnCheckedChangeListener { _, v -> Store.setFlag(this, "anim", v) }
        col.addView(an, lp(-1, dp(56)))
        val vo = Switch(this); vo.text = "ALPHA speaks the task with reminders"; vo.setTextColor(Color.WHITE)
        vo.isChecked = Store.flag(this, "voice", true)
        vo.setOnCheckedChangeListener { _, v -> Store.setFlag(this, "voice", v) }
        col.addView(vo, lp(-1, dp(52)))
        val tl = lp(-2, -2); tl.topMargin = dp(8)
        col.addView(chip("PLAY ALPHA CHIME") { Sfx.play(this, "chime", true) }, tl)
        val nt = label("Reminders ring at the start time of every task in your routine. Allow notifications if Android asks.", 12f, lav)
        nt.setPadding(0, dp(12), 0, 0); col.addView(nt)
        return sv
    }

    private fun layoutEditor() {
        val box = LinearLayout(this); box.orientation = LinearLayout.VERTICAL
        val v = LayoutView(this); val bar = LinearLayout(this)
        for ((n, f) in listOf<Pair<String, () -> Unit>>("SMALLER" to { v.resize(-5) }, "BIGGER" to { v.resize(5) },
                "RESET" to { v.reset() }, "DONE" to { select(5) }))
            bar.addView(chip(n, f), LinearLayout.LayoutParams(0, -2, 1f))
        box.addView(bar); box.addView(v, LinearLayout.LayoutParams(-1, 0, 1f))
        frame.removeAllViews(); frame.addView(box)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        val uri = data?.data ?: return
        if (req != 21 || res != RESULT_OK) return
        try {
            contentResolver.openInputStream(uri)!!.use { i -> Themes.file(this).outputStream().use { i.copyTo(it) } }
            Store.setNum(this, "theme", -1)
            Store.setNum(this, "wallv", Store.num(this, "wallv", 0) + 1)
            Toast.makeText(this, "Your wallpaper is applied", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) { Toast.makeText(this, "Could not open that picture", Toast.LENGTH_SHORT).show() }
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
