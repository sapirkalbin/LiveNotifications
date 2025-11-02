package com.example.ongoingnotificationoptions

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.NotificationManager.IMPORTANCE_DEFAULT
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import java.util.logging.Level
import java.util.logging.Logger

object SnackbarNotificationManager {
    private lateinit var notificationManager: NotificationManager
    private lateinit var appContext: Context
    const val CHANNEL_ID = "live_updates_channel_id"
    private const val CHANNEL_NAME = "live_updates_channel_name"
    private const val NOTIFICATION_ID = 1234

    fun initialize(context: Context, notifManager: NotificationManager) {
        notificationManager = notifManager
        appContext = context.applicationContext
        val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, IMPORTANCE_DEFAULT)
        notificationManager.createNotificationChannel(channel)
    }

    private enum class OrderState(val delay: Long, val title: String, val text: String, val progress: Int, val indeterminate: Boolean) {
        INITIALIZING(5000, "Placing order", "Confirming with bakery...", 0, true),
        FOOD_PREPARATION(9000, "Preparing order", "Next: delivery", 25, false),
        FOOD_ENROUTE(13000, "Order en route", "On the way", 50, false),
        FOOD_ARRIVING(18000, "Arrival", "Dropped off", 75, false),
        ORDER_COMPLETE(21000, "Order complete", "Enjoy your snack!", 100, false)
    }

    fun start() {
        for (state in OrderState.entries) {
            Handler(Looper.getMainLooper()).postDelayed({
                val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setContentTitle(state.title)
                    .setContentText(state.text)
                    .setOngoing(true)

                if (state.indeterminate) {
                    builder.setProgress(0, 0, true)
                } else {
                    builder.setProgress(100, state.progress, false)
                }

                try {
                    val bmp = BitmapFactory.decodeResource(appContext.resources, R.drawable.cupcake)
                    builder.setLargeIcon(bmp)
                } catch (_: Throwable) { }

                val notification = builder.build()

                try {
                    Logger.getLogger("canPostPromotedNotifications")
                        .log(Level.INFO, notificationManager.canPostPromotedNotifications().toString())
                } catch (t: Throwable) {
                    Logger.getLogger("canPostPromotedNotifications").log(Level.INFO, "error checking promoted: ${t.message}")
                }

                notificationManager.notify(NOTIFICATION_ID, notification)
            }, state.delay)
        }
    }

    fun isPostPromotionsEnabled(): Boolean {
        return notificationManager.canPostPromotedNotifications()
    }
}