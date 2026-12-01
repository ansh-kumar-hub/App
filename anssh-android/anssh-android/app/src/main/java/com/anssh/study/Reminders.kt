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
import java.util.Calendar

object Reminders {
    const val CH = "alpha_reminders"

    fun sound(ctx: Context): Uri = Uri.parse("android.resource://" + ctx.packageName + "/raw/chime")

    fun channel(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CH) != null) return
        val ch = NotificationChannel(CH, "ALPHA reminders", NotificationManager.IMPORTANCE_HIGH)
        ch.setSound(sound(ctx), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        nm.createNotificationChannel(ch)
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
        if (i.action != Intent.ACTION_BOOT_COMPLETED && Store.flag(ctx, "remind", false)) {
            Plan.load(ctx)
            val cur = Plan.now().cur
            if (cur != null) {
                Reminders.channel(ctx)
                val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
                val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, Reminders.CH) else Notification.Builder(ctx)
                b.setSmallIcon(android.R.drawable.ic_menu_agenda)
                b.setContentTitle("ALPHA: " + cur.name)
                b.setContentText(Plan.fmt(cur.start) + " - " + Plan.fmt(cur.end) + "  |  starting now")
                b.setAutoCancel(true); b.setContentIntent(open)
                if (Build.VERSION.SDK_INT < 26) b.setSound(Reminders.sound(ctx))
                val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                try { nm.notify(1, b.build()) } catch (e: Exception) { }
            }
        }
        Reminders.schedule(ctx)
    }
}
