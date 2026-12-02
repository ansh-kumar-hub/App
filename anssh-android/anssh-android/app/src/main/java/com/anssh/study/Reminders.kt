package com.anssh.study
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.util.Calendar

object Reminders {
    private val ids = listOf("alpha_s1", "alpha_b1", "alpha_t1")
    private val snd = listOf("study_alert", "break_alert", "test_alert")
    private val titles = listOf("ALPHA study alerts", "ALPHA break alerts", "ALPHA mock test alerts")

    fun sound(ctx: Context, kind: Int): Uri = Uri.parse("android.resource://" + ctx.packageName + "/raw/" + snd[kind])
    fun chId(kind: Int): String = ids[kind]

    fun channel(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        for (k in 0..2) {
            if (nm.getNotificationChannel(ids[k]) != null) continue
            val ch = NotificationChannel(ids[k], titles[k], NotificationManager.IMPORTANCE_HIGH)
            ch.setSound(sound(ctx, k), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            nm.createNotificationChannel(ch)
        }
    }

    private fun nextStart(): Long? {
        val now = System.currentTimeMillis(); var best = Long.MAX_VALUE
        for (x in Plan.raw) {
            val c = Calendar.getInstance()
            c.set(Calendar.HOUR_OF_DAY, x.start / 60); c.set(Calendar.MINUTE, x.start % 60)
            c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
            if (c.timeInMillis <= now + 1000) c.add(Calendar.DAY_OF_MONTH, 1)
            if (c.timeInMillis < best) best = c.timeInMillis
        }
        return if (best == Long.MAX_VALUE) null else best
    }

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(ctx, 7, Intent(ctx, AlarmReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.cancel(pi)
        if (!Store.flag(ctx, "remind", false)) return
        Plan.load(ctx)
        val t = nextStart() ?: return
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
            else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        Reminders.schedule(ctx)
        if (i.action == Intent.ACTION_BOOT_COMPLETED || !Store.flag(ctx, "remind", false)) return
        Plan.load(ctx)
        val cur = Plan.now().cur ?: return
        Reminders.channel(ctx)
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, Reminders.chId(cur.kind)) else Notification.Builder(ctx)
        b.setSmallIcon(android.R.drawable.ic_menu_agenda)
        b.setContentTitle("ALPHA: " + cur.name)
        b.setContentText(Plan.fmt(cur.start) + " - " + Plan.fmt(cur.end) + "  |  starting now")
        b.setAutoCancel(true); b.setContentIntent(open)
        if (Build.VERSION.SDK_INT < 26) b.setSound(Reminders.sound(ctx, cur.kind))
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try { nm.notify(1, b.build()) } catch (e: Exception) { }
        if (Store.flag(ctx, "voice", true)) {
            val pr = goAsync(); var fin = false
            val finish: () -> Unit = { if (!fin) { fin = true; try { pr.finish() } catch (e: Exception) { } } }
            val msg = "Alpha here. " + cur.name + " starts now. " + Plan.dur(cur.end - cur.start) + " on the clock."
            val h = Handler(Looper.getMainLooper())
            h.postDelayed({ Voice.say(ctx, msg) { finish() } }, 1800L)
            h.postDelayed({ finish() }, 9000L)
        }
    }
}
