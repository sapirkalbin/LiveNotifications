package com.example.ongoingnotificationoptions

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.ongoingnotificationoptions.appwidget.TimerWidgetProvider
import kotlinx.coroutines.*
import java.util.concurrent.TimeUnit

class TimerForegroundService : Service() {

    private var timerJob: Job? = null
    private var startTime: Long = 0L

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            else -> startTimer()
        }
        return START_STICKY
    }

    private fun startTimer() {
        if (timerJob?.isActive == true) return

        startTime = System.currentTimeMillis()

        timerJob = CoroutineScope(Dispatchers.Default).launch {
            while (isActive) {
                val elapsed = System.currentTimeMillis() - startTime
                val minutes = TimeUnit.MILLISECONDS.toMinutes(elapsed)
                val seconds = TimeUnit.MILLISECONDS.toSeconds(elapsed) % 60
                val formatted = String.format("%02d:%02d", minutes, seconds)

                // Update notification
                updateNotification(formatted)

                // Update widget
                TimerWidgetProvider.refreshAllWidgets(this@TimerForegroundService, formatted)

                delay(1000)
            }
        }
    }

    private fun updateNotification(time: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Timer Running")
            .setContentText("Elapsed: $time")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        timerJob?.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Timer Channel",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "timer_channel"
        private const val NOTIFICATION_ID = 1
        const val ACTION_STOP = "STOP_TIMER"
    }
}