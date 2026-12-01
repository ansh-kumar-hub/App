package com.anssh.study
import android.content.Context
import android.media.MediaPlayer

object Sfx {
    fun play(ctx: Context, name: String, force: Boolean = false) {
        if (!force && !Store.flag(ctx, "sound", true)) return
        val id = ctx.resources.getIdentifier(name, "raw", ctx.packageName)
        if (id == 0) return
        try {
            val mp = MediaPlayer.create(ctx.applicationContext, id) ?: return
            mp.setOnCompletionListener { it.release() }
            mp.start()
        } catch (e: Exception) { }
    }
}
