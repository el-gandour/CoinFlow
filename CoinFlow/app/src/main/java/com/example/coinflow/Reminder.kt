package com.example.coinflow

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

// Schedules / cancels the daily reminder (the time is chosen in Settings).
object Reminder {

    private fun pending(ctx: Context): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, 1, Intent(ctx, ReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    // Sets ONE alarm for the next time the clock shows hour:minute.
    // After it rings, the receiver sets the next one (so it repeats every day).
    fun schedule(ctx: Context, hour: Int, minute: Int) {
        val alarm = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pending(ctx))

        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, hour)
        c.set(Calendar.MINUTE, minute)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)

        val canBeExact = Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms()
        try {
            if (canBeExact) {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.timeInMillis, pending(ctx))
            } else {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.timeInMillis, pending(ctx))
            }
        } catch (e: SecurityException) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, c.timeInMillis, pending(ctx))
        }
    }

    // Used after an alarm rings or after the phone restarts: read the saved settings.
    fun scheduleFromSettings(ctx: Context) {
        val prefs = ctx.getSharedPreferences("coinflow", Context.MODE_PRIVATE)
        if (prefs.getBoolean("reminder", false)) {
            schedule(ctx, prefs.getInt("reminder_hour", 21), prefs.getInt("reminder_minute", 0))
        }
    }

    // Creates the notification channel (the app then appears in the phone's notification settings)
    fun createChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel("reminder", "Daily reminder", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
    }

    fun cancel(ctx: Context) {
        val alarm = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pending(ctx))
    }

    // Shows the notification right now. Returns false if the phone blocks notifications.
    fun showNow(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false

        createChannel(ctx)
        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val open = PendingIntent.getActivity(
            ctx, 2, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(ctx, "reminder")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Coin Flow")
            .setContentText("Add today's expenses")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(1, notification)
        return true
    }
}

// Runs when the alarm rings: shows the notification and sets tomorrow's alarm.
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Reminder.showNow(context)
        Reminder.scheduleFromSettings(context)
    }
}

// Runs after the phone restarts (alarms are erased on restart, so we set it again).
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Reminder.scheduleFromSettings(context)
    }
}