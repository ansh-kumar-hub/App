package com.anssh.study
import android.content.Context

object Store {
    private val keep = setOf("routine", "theme", "remind", "sound")
    private fun p(c: Context) = c.getSharedPreferences("anssh", Context.MODE_PRIVATE)
    fun on(c: Context, k: String) = p(c).getBoolean(k, false)
    fun set(c: Context, k: String, v: Boolean) = p(c).edit().putBoolean(k, v).apply()
    fun flip(c: Context, k: String) = set(c, k, !on(c, k))
    // clears task ticks only; routine and settings are kept
    fun clear(c: Context) {
        val sp = p(c); val e = sp.edit()
        for (k in sp.all.keys) if (k !in keep) e.remove(k)
        e.apply()
    }
    fun routine(c: Context): String? = p(c).getString("routine", null)
    fun setRoutine(c: Context, s: String?) {
        val e = p(c).edit()
        if (s == null) e.remove("routine") else e.putString("routine", s)
        e.apply()
    }
    fun num(c: Context, k: String, d: Int) = p(c).getInt(k, d)
    fun setNum(c: Context, k: String, v: Int) = p(c).edit().putInt(k, v).apply()
    fun flag(c: Context, k: String, d: Boolean) = p(c).getBoolean(k, d)
    fun setFlag(c: Context, k: String, v: Boolean) = p(c).edit().putBoolean(k, v).apply()
}
