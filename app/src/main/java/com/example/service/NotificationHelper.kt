package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat

class NotificationHelper(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val alertsChannel = NotificationChannel(
                ALERTS_CHANNEL_ID,
                "Goal Limits & Break Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies when scrolling limits or goal milestones are reached"
            }

            val accountabilityChannel = NotificationChannel(
                ACCOUNTABILITY_CHANNEL_ID,
                "Accountability Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies when accountability partners hit limits or request extensions"
            }

            notificationManager.createNotificationChannel(alertsChannel)
            notificationManager.createNotificationChannel(accountabilityChannel)
        }
    }

    fun sendGoalWarningNotification(currentCount: Int, maxLimit: Int, typeName: String) {
        val title = "Approaching $typeName Limit"
        val message = "You have watched $currentCount of your $maxLimit daily $typeName. Take a breather!"

        val notification = NotificationCompat.Builder(context, ALERTS_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(WARN_NOTIF_ID, notification)
    }

    fun sendGoalReachedNotification(typeName: String) {
        val title = "Daily Limit Reached!"
        val message = "You've reached today's $typeName scrolling goal. Great effort — step away and recharge!"

        val notification = NotificationCompat.Builder(context, ALERTS_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(REACHED_NOTIF_ID, notification)
    }

    fun sendBreakReminderNotification() {
        val title = "10-Minute Break Reminder"
        val message = "You've been continuously scrolling. Take a 10-minute break to protect your attention span."

        val notification = NotificationCompat.Builder(context, ALERTS_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(BREAK_NOTIF_ID, notification)
    }

    fun sendAccountabilityAlert(partnerName: String, alertText: String) {
        val notification = NotificationCompat.Builder(context, ACCOUNTABILITY_CHANNEL_ID)
            .setContentTitle("Accountability Alert from $partnerName")
            .setContentText(alertText)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(PARTNER_NOTIF_ID, notification)
    }

    companion object {
        const val ALERTS_CHANNEL_ID = "reelstop_alerts"
        const val ACCOUNTABILITY_CHANNEL_ID = "reelstop_accountability"

        const val WARN_NOTIF_ID = 3001
        const val REACHED_NOTIF_ID = 3002
        const val BREAK_NOTIF_ID = 3003
        const val PARTNER_NOTIF_ID = 3004
    }
}
