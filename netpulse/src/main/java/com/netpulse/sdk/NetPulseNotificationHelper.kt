package com.netpulse.sdk
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

internal class NetPulseNotificationHelper(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "netpulse_network_inspector"
        private const val NOTIFICATION_ID = 9091
    }

    init {
        createChannel()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "NetPulse API Inspector",
                NotificationManager.IMPORTANCE_LOW // Silent notification (no sound spam)
            ).apply {
                description = "Shows live HTTP API call logs from NetPulse SDK"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    fun showLogNotification(latestLog: NetworkLog) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(context, NetPulseActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusText = latestLog.statusCode?.toString() ?: "FAILED"
        val title = "${latestLog.method} ${latestLog.shortEndpoint}"
        val summary = "Status: $statusText • ${latestLog.durationMs} ms" +
                (latestLog.errorMessage?.let { " • $it" } ?: "")

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("NetPulse: $title")
            .setContentText(summary)
            .setContentIntent(pendingIntent)
            .setAutoCancel(false)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}
