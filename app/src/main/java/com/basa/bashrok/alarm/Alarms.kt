package com.basa.bashrok.alarm

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.basa.bashrok.MainActivity
import com.basa.bashrok.R
import com.basa.bashrok.data.Countdown
import com.basa.bashrok.data.Store

private const val EXTRA_ID = "id"
private const val EXTRA_KIND = "kind"
private const val KIND_END = "end"
private const val KIND_WARN = "warn"
private const val DAY = 86_400_000L

object AlarmScheduler {

    fun schedule(ctx: Context, c: Countdown) {
        cancel(ctx, c.id)
        val now = System.currentTimeMillis()
        if (c.endMillis > now) set(ctx, c.endMillis, intent(ctx, c.id, KIND_END, true)!!)
        if (c.warnDays > 0) {
            val w = c.endMillis - c.warnDays * DAY
            if (w > now) set(ctx, w, intent(ctx, c.id, KIND_WARN, true)!!)
        }
    }

    fun cancel(ctx: Context, id: Long) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        for (k in listOf(KIND_END, KIND_WARN)) {
            intent(ctx, id, k, false)?.let { am.cancel(it); it.cancel() }
        }
    }

    fun rescheduleAll(ctx: Context) {
        Store.countdowns.forEach { schedule(ctx, it) }
    }

    private fun intent(ctx: Context, id: Long, kind: String, create: Boolean): PendingIntent? {
        val i = Intent(ctx, AlarmReceiver::class.java).apply {
            // jedinstvena akcija = svaki rok ima svoj alarm
            action = "com.basa.bashrok.ALARM.$kind.$id"
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_KIND, kind)
        }
        val mode = if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        val flags = PendingIntent.FLAG_IMMUTABLE or mode
        return PendingIntent.getBroadcast(ctx, 0, i, flags)
    }

    private fun set(ctx: Context, time: Long, pi: PendingIntent) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val exactOk = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        try {
            if (exactOk) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi)
        }
    }
}

object Notifs {
    private const val CH_ALARM = "bashrok_alarm_v1"
    private const val CH_WARN = "bashrok_warn_v1"

    fun ensureChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val alarm = NotificationChannel(CH_ALARM, "Istekli rokovi (alarm)", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Zvoni kad neki rok istekne"
            setSound(sound, attrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 700, 300, 700, 300, 1200)
            enableLights(true)
            lightColor = 0xFF8A5CFF.toInt()
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val warn = NotificationChannel(CH_WARN, "Upozorenja prije roka", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Podsjetnik X dana prije isteka"
            enableVibration(true)
        }
        nm.createNotificationChannels(listOf(alarm, warn))
    }

    fun show(ctx: Context, c: Countdown, alarm: Boolean) {
        ensureChannels(ctx)
        val open = PendingIntent.getActivity(
            ctx, c.id.hashCode(),
            Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_COUNTDOWN, c.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val title = if (alarm) "${c.emoji} ${c.title} — ISTEKLO!" else "${c.emoji} ${c.title} ističe za ${c.warnDays} ${dana(c.warnDays.toLong())}"
        val text = when {
            alarm && c.description.isNotBlank() -> c.description
            alarm -> "Rok je upravo istekao. Dodirni za detalje."
            else -> "Vrijeme je da se pobrineš za ovo na vrijeme."
        }
        val n = NotificationCompat.Builder(ctx, if (alarm) CH_ALARM else CH_WARN)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(if (alarm) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setColor(0xFF8A5CFF.toInt())
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        // alarm zvoni u krug dok ga ne otvoriš / skloniš
        if (alarm) n.flags = n.flags or Notification.FLAG_INSISTENT
        try {
            NotificationManagerCompat.from(ctx).notify(c.id.hashCode() + if (alarm) 0 else 1, n)
        } catch (_: SecurityException) {
        }
    }
}

fun dana(n: Long): String = if (n % 10 == 1L && n % 100 != 11L) "dan" else "dana"

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Store.init(ctx.applicationContext)
        val id = intent.getLongExtra(EXTRA_ID, 0L)
        val kind = intent.getStringExtra(EXTRA_KIND) ?: KIND_END
        val c = Store.countdowns.firstOrNull { it.id == id } ?: return
        Notifs.show(ctx, c, kind == KIND_END)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Store.init(ctx.applicationContext)
        AlarmScheduler.rescheduleAll(ctx)
    }
}
