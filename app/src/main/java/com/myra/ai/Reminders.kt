package com.myra.ai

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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object Reminders {
    const val CHANNEL = "myra_reminders"

    fun createChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(CHANNEL, "MYRA reminders", NotificationManager.IMPORTANCE_HIGH)
        ch.description = "Reminders you set in MYRA AI"
        nm.createNotificationChannel(ch)
    }

    private fun pending(ctx: Context, taskId: Long, title: String, flags: Int): PendingIntent? {
        val i = Intent(ctx, ReminderReceiver::class.java)
        i.putExtra("id", taskId)
        i.putExtra("title", title)
        return PendingIntent.getBroadcast(ctx, taskId.toInt(), i, flags or PendingIntent.FLAG_IMMUTABLE)
    }

    fun schedule(ctx: Context, taskId: Long, title: String, atMillis: Long) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pending(ctx, taskId, title, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pi)
    }

    fun cancel(ctx: Context, taskId: Long) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pending(ctx, taskId, "", PendingIntent.FLAG_NO_CREATE) ?: return
        am.cancel(pi)
        pi.cancel()
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Reminder"
        val id = intent.getLongExtra("id", 0L)
        Reminders.createChannel(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(context, Reminders.CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("MYRA reminder")
            .setContentText(title)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(context).notify(id.toInt(), n)
    }
}
