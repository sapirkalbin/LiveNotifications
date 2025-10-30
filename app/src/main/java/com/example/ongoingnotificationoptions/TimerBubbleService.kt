package com.example.ongoingnotificationoptions

import androidx.core.graphics.drawable.IconCompat
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat

@RequiresApi(Build.VERSION_CODES.R)
class TimerBubbleService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("TimerBubbleService", "onStartCommand called")
        return try {
            val bubbleIntent = Intent(this, MainActivity::class.java)
            val bubblePendingIntent = PendingIntent.getActivity(
                this, 0, bubbleIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Bubble Timer")
                .setShortcutId("timer_bubble")
                .setBubbleMetadata(
                    NotificationCompat.BubbleMetadata.Builder(
                        bubblePendingIntent,
                        IconCompat.createWithResource(this, R.drawable.ic_launcher_foreground)
                    )
                        .setAutoExpandBubble(true)
                        .setDesiredHeight(400)
                        .build()
                )
                .setOngoing(true)
                .build()

            startForeground(1002, notification)
            START_STICKY
        } catch (e: Exception) {
            Log.e("TimerBubbleService", "Error in onStartCommand", e)
            stopSelf()
            START_NOT_STICKY
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}