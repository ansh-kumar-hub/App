package com.anssh.study
import android.content.Context

object Store {
    private fun p(c: Context) = c.getSharedPreferences("anssh", Context.MODE_PRIVATE)
    fun on(c: Context, k: String) = p(c).getBoolean(k, false)
    fun set(c: Context, k: String, v: Boolean) = p(c).edit().putBoolean(k, v).apply()
    fun flip(c: Context, k: String) = set(c, k, !on(c, k))
    // clears ticks only; the saved routine is kept
    fun clear(c: Context) {
        val sp = p(c); val e = sp.edit()
        for (k in sp.all.keys) if (k != "routine") e.remove(k)
        e.apply()
    }
    fun routine(c: Context): String? = p(c).getString("routine", null)
    fun setRoutine(c: Context, s: String?) {
        val e = p(c).edit()
        if (s == null) e.remove("routine") else e.putString("routine", s)
        e.apply()
    }
}
