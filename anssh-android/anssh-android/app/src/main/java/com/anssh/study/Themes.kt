package com.anssh.study
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

object Themes {
    val names = listOf("Violet Night", "Aurora", "Ocean Deep", "Sunset Ember", "Neon Grid", "Galaxy Dust", "Forest Mist", "Golden Hour", "Arctic Ice", "Crimson Void", "Cyber Teal", "Midnight Rose", "Solar Flare", "Deep Space", "Lavender Haze", "Matrix Hex")
    private var cache: Bitmap? = null
    private var ck = ""

    private fun rid(ctx: Context, t: Int, land: Boolean) =
        ctx.resources.getIdentifier("t${t}_" + (if (land) "land" else "port"), "drawable", ctx.packageName)

    private fun decode(ctx: Context, id: Int, w: Int, h: Int): Bitmap? {
        return try {
            val o = BitmapFactory.Options(); o.inJustDecodeBounds = true; o.inScaled = false
            BitmapFactory.decodeResource(ctx.resources, id, o)
            var s = 1
            while (o.outWidth / (s * 2) >= w && o.outHeight / (s * 2) >= h) s *= 2
            val o2 = BitmapFactory.Options(); o2.inSampleSize = s; o2.inScaled = false
            BitmapFactory.decodeResource(ctx.resources, id, o2)
        } catch (e: Throwable) { null }
    }

    fun bitmap(ctx: Context, t: Int, land: Boolean, w: Int, h: Int): Bitmap? {
        if (w <= 0 || h <= 0) return null
        val key = "$t$land$w$h"
        if (key == ck && cache != null) return cache
        val id = rid(ctx, t, land); if (id == 0) return null
        val b = decode(ctx, id, w, h)
        if (b != null) { cache = b; ck = key }
        return b
    }

    fun thumb(ctx: Context, t: Int): Bitmap? {
        val id = rid(ctx, t, true); if (id == 0) return null
        return decode(ctx, id, 380, 230)
    }
}
