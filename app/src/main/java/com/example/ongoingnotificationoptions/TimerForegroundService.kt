package com.example.ongoingnotificationoptions

import android.app.Service
import android.app.NotificationManager
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat

class TimerForegroundService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var endTime = System.currentTimeMillis() + 60 * 60 * 1000L // 1 hour

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("TimerForegroundService", "onStartCommand called")
        return try {
            // Start as foreground service with notification
            startForeground(1001, buildNotification("מחשבת זמן..."))
            startUpdating()
            START_STICKY
        } catch (e: Exception) {
            Log.e("TimerForegroundService", "Error in onStartCommand", e)
            stopSelf()
            START_NOT_STICKY
        }
    }

    private fun buildNotification(text: String) =
        NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Foreground Timer")
            .setContentText(text)
            .setOngoing(true)
            .build()

    private val runnable = object : Runnable {
        override fun run() {
            try {
                val remaining = endTime - System.currentTimeMillis()
                if (remaining <= 0L) {
                    stopForeground(true)
                    stopSelf()
                    return
                }
                val minutes = (remaining / 1000) / 60
                val seconds = (remaining / 1000) % 60
                val text = "נותרו %02d:%02d".format(minutes, seconds)

                // Update the same notification
                val nm = getSystemService(NotificationManager::class.java)
                nm.notify(1001, buildNotification(text))

                handler.postDelayed(this, 1000)
            } catch (e: Exception) {
                Log.e("TimerForegroundService", "Error in runnable", e)
                stopSelf()
            }
        }
    }

    private fun startUpdating() {
        handler.post(runnable)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}