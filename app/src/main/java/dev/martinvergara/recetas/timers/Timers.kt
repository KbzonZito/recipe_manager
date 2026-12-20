package dev.martinvergara.recetas.timers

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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dev.martinvergara.recetas.Graph
import dev.martinvergara.recetas.MainActivity
import dev.martinvergara.recetas.R
import dev.martinvergara.recetas.core.parse.Durations
import dev.martinvergara.recetas.data.TimerEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * Kitchen timers and dough-schedule reminders. Each one is a row in the database plus an exact
 * alarm, so they ring with the app closed and survive a reboot. While running, a quiet notification
 * counts down; when it ends, a loud one rings until dismissed.
 */
object Timers {
    private fun post(context: Context, id: Int, notification: android.app.Notification) {
        if (context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    private const val CHANNEL_RUNNING = "timers_running"
    private const val CHANNEL_DONE = "timers_done"
    const val ACTION_FIRE = "dev.martinvergara.recetas.timer.FIRE"
    const val ACTION_ADD_MINUTE = "dev.martinvergara.recetas.timer.ADD_MINUTE"
    const val ACTION_PAUSE = "dev.martinvergara.recetas.timer.PAUSE"
    const val ACTION_RESUME = "dev.martinvergara.recetas.timer.RESUME"
    const val ACTION_CANCEL = "dev.martinvergara.recetas.timer.CANCEL"
    const val EXTRA_ID = "timer_id"
    const val EXTRA_OPEN_TIMERS = "open_timers"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dao get() = Graph.db.timers()

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_RUNNING, context.getString(R.string.channel_running), NotificationManager.IMPORTANCE_LOW).apply {
                setShowBadge(false)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_DONE, context.getString(R.string.channel_done), NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                )
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 300, 500, 300, 500)
                setBypassDnd(false)
            },
        )
    }

    suspend fun start(context: Context, label: String, durationMs: Long): Long {
        val timer = TimerEntity(label = label, durationMs = durationMs, endsAt = System.currentTimeMillis() + durationMs)
        val id = dao.insert(timer)
        arm(context, timer.copy(id = id))
        return id
    }

    suspend fun remind(context: Context, label: String, atMillis: Long): Long? {
        if (atMillis <= System.currentTimeMillis()) return null
        val timer = TimerEntity(label = label, durationMs = 0, endsAt = atMillis, reminder = true)
        val id = dao.insert(timer)
        arm(context, timer.copy(id = id))
        return id
    }

    suspend fun pause(context: Context, id: Long) {
        val t = dao.get(id) ?: return
        val ends = t.endsAt ?: return
        val paused = t.copy(endsAt = null, remainingMs = (ends - System.currentTimeMillis()).coerceAtLeast(0))
        dao.update(paused)
        cancelAlarm(context, id)
        notifyRunning(context, paused)
    }

    suspend fun resume(context: Context, id: Long) {
        val t = dao.get(id) ?: return
        val left = t.remainingMs ?: return
        val running = t.copy(endsAt = System.currentTimeMillis() + left, remainingMs = null)
        dao.update(running)
        arm(context, running)
    }

    suspend fun addMinute(context: Context, id: Long) {
        val t = dao.get(id) ?: return
        val updated = when {
            t.ringing -> t.copy(ringing = false, endsAt = System.currentTimeMillis() + 60_000, remainingMs = null, durationMs = t.durationMs + 60_000)
            t.endsAt != null -> t.copy(endsAt = t.endsAt + 60_000, durationMs = t.durationMs + 60_000)
            t.remainingMs != null -> t.copy(remainingMs = t.remainingMs + 60_000, durationMs = t.durationMs + 60_000)
            else -> t
        }
        dao.update(updated)
        NotificationManagerCompat.from(context).cancel(doneId(id))
        if (updated.endsAt != null) arm(context, updated) else notifyRunning(context, updated)
    }

    /** Stops and removes a timer (also silences it when ringing). */
    suspend fun cancel(context: Context, id: Long) {
        dao.delete(id)
        cancelAlarm(context, id)
        val nm = NotificationManagerCompat.from(context)
        nm.cancel(runningId(id))
        nm.cancel(doneId(id))
    }

    /** Called by the alarm. */
    suspend fun fire(context: Context, id: Long) {
        val t = dao.get(id) ?: return
        dao.update(t.copy(ringing = true, endsAt = null, remainingMs = 0))
        val nm = NotificationManagerCompat.from(context)
        nm.cancel(runningId(id))
        val title = if (t.reminder) context.getString(R.string.reminder_now) else context.getString(R.string.timer_done)
        val notification = NotificationCompat.Builder(context, CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(t.label.ifBlank { title })
            .setContentText(if (t.label.isBlank()) "" else title)
            .setCategory(if (t.reminder) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(openApp(context, id))
            .setDeleteIntent(action(context, ACTION_CANCEL, id))
            .setAutoCancel(true)
            .apply { if (!t.reminder) addAction(0, context.getString(R.string.timer_plus_minute), action(context, ACTION_ADD_MINUTE, id)) }
            .addAction(0, context.getString(R.string.timer_stop), action(context, ACTION_CANCEL, id))
            .build()
            .apply { flags = flags or Notification.FLAG_INSISTENT }
        post(context, doneId(id), notification)
    }

    /** After a reboot or an update alarms are gone: arm them again; the ones that passed ring now. */
    suspend fun rearmAll(context: Context) {
        val now = System.currentTimeMillis()
        dao.all().forEach { t ->
            when {
                t.endsAt != null && t.endsAt <= now -> fire(context, t.id)
                t.endsAt != null -> arm(context, t)
                t.remainingMs != null && !t.ringing -> notifyRunning(context, t)
            }
        }
    }

    private fun arm(context: Context, t: TimerEntity) {
        val ends = t.endsAt ?: return
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = action(context, ACTION_FIRE, t.id)
        if (am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ends, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ends, pi)
        }
        notifyRunning(context, t)
    }

    private fun cancelAlarm(context: Context, id: Long) {
        context.getSystemService(AlarmManager::class.java).cancel(action(context, ACTION_FIRE, id))
    }

    private fun notifyRunning(context: Context, t: TimerEntity) {
        val running = t.endsAt != null
        val builder = NotificationCompat.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(t.label.ifBlank { context.getString(if (t.reminder) R.string.reminder else R.string.timer) })
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setContentIntent(openApp(context, t.id))
        if (t.reminder && t.endsAt != null) {
            builder.setContentText(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(t.endsAt)))
                .setShowWhen(true).setWhen(t.endsAt)
                .addAction(0, context.getString(R.string.cancel), action(context, ACTION_CANCEL, t.id))
        } else if (running) {
            builder.setUsesChronometer(true).setChronometerCountDown(true).setShowWhen(true).setWhen(t.endsAt!!)
                .addAction(0, context.getString(R.string.timer_plus_minute), action(context, ACTION_ADD_MINUTE, t.id))
                .addAction(0, context.getString(R.string.timer_pause), action(context, ACTION_PAUSE, t.id))
                .addAction(0, context.getString(R.string.cancel), action(context, ACTION_CANCEL, t.id))
        } else {
            builder.setContentText(context.getString(R.string.timer_paused_at, Durations.clock((t.remainingMs ?: 0) / 1000)))
                .addAction(0, context.getString(R.string.timer_resume), action(context, ACTION_RESUME, t.id))
                .addAction(0, context.getString(R.string.cancel), action(context, ACTION_CANCEL, t.id))
        }
        post(context, runningId(t.id), builder.build())
    }

    private fun runningId(id: Long) = 10_000 + id.toInt()
    private fun doneId(id: Long) = 20_000 + id.toInt()

    private fun action(context: Context, action: String, id: Long): PendingIntent = PendingIntent.getBroadcast(
        context, (action.hashCode() * 31 + id).toInt(),
        Intent(context, TimerReceiver::class.java).setAction(action).putExtra(EXTRA_ID, id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun openApp(context: Context, id: Long): PendingIntent = PendingIntent.getActivity(
        context, id.toInt(),
        Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_TIMERS, true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun launch(block: suspend () -> Unit) {
        scope.launch { block() }
    }
}

class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(Timers.EXTRA_ID, -1)
        if (id < 0) return
        val pending = goAsync()
        Timers.launch {
            try {
                when (intent.action) {
                    Timers.ACTION_FIRE -> Timers.fire(context, id)
                    Timers.ACTION_ADD_MINUTE -> Timers.addMinute(context, id)
                    Timers.ACTION_PAUSE -> Timers.pause(context, id)
                    Timers.ACTION_RESUME -> Timers.resume(context, id)
                    Timers.ACTION_CANCEL -> Timers.cancel(context, id)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Timers.launch {
            try {
                Timers.rearmAll(context)
            } finally {
                pending.finish()
            }
        }
    }
}
