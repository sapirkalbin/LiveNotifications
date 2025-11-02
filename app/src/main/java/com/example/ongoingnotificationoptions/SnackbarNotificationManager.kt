package com.example.ongoingnotificationoptions

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat

object SnackbarNotificationManager {
    private lateinit var notificationManager: NotificationManager
    private lateinit var appContext: Context
    const val CHANNEL_ID = "live_updates_channel_id"
    private const val CHANNEL_NAME = "live_updates_channel_name"
    private const val NOTIFICATION_ID = 1234

    fun initialize(context: Context, notifManager: NotificationManager) {
        notificationManager = notifManager
        appContext = context.applicationContext
        // Use HIGH importance so the notification can appear as a heads-up/banner when posted.
        // Note: if the channel was already created with a different importance on the device,
        // changing the code won't modify the existing channel importance. During development
        // you may need to uninstall the app or delete the channel (notificationManager.deleteNotificationChannel(CHANNEL_ID))
        // to see the new behavior.
        val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH)
        channel.enableVibration(true)
        channel.importance = NotificationManager.IMPORTANCE_HIGH
        notificationManager.createNotificationChannel(channel)
    }

    private enum class OrderState(val delay: Long, val title: String, val text: String, val progress: Int, val indeterminate: Boolean) {
        INITIALIZING(5000, "Placing order", "Confirming with bakery...", 0, true),
        FOOD_PREPARATION(9000, "Preparing order", "Next: delivery", 25, false),
        FOOD_ENROUTE(13000, "Order en route", "On the way", 50, false),
        FOOD_ARRIVING(18000, "Arrival", "Dropped off", 75, false),
        ORDER_COMPLETE(21000, "Order complete", "Enjoy your snack!", 100, false)
    }

    private var handler: Handler? = null
    private var updateEtaRunnable: Runnable? = null
    private var countdownWatcher: Runnable? = null
    private var stateIndex: Int = 0

    // start the notification flow and the delivery countdown. totalSeconds controls the ETA/progress
    fun start(totalSeconds: Int) {
        // reset previous state
        handler?.removeCallbacksAndMessages(null)
        handler = Handler(Looper.getMainLooper())
        updateEtaRunnable?.let { handler?.removeCallbacks(it) }
        updateEtaRunnable = null
        countdownWatcher?.let { handler?.removeCallbacks(it) }
        countdownWatcher = null
        DeliveryCountdown.stop()
        stateIndex = 0

        // begin processing states sequentially
        processState(stateIndex, totalSeconds)
    }

    // process a state at the given index; if it's COUNTDOWN we wait for the countdown to finish
    private fun processState(index: Int, totalSeconds: Int) {
        if (index >= OrderState.entries.size) return
        val state = OrderState.entries[index]

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(state.title)
            .setContentText(state.text)
            .setOngoing(true)
            // Request high priority for compatibility with older devices
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            // Use defaults (sound/vibrate) so the system may show a heads-up/banner
            .setDefaults(NotificationCompat.DEFAULT_ALL)

        if (state.indeterminate) {
            builder.setProgress(0, 0, true)
        } else {
            builder.setProgress(100, state.progress, false)
        }

        try {
            val bmp = BitmapFactory.decodeResource(appContext.resources, R.drawable.cupcake)
            builder.setLargeIcon(bmp)
        } catch (_: Throwable) { }

        // If COUNTDOWN stage, start countdown now and show ETA/progress. Pause progression until countdown finishes.
        if (state == OrderState.FOOD_ARRIVING) {
            DeliveryCountdown.start(totalSeconds)
            val total = DeliveryCountdown.totalSeconds
            val remaining = DeliveryCountdown.remainingSeconds
            builder.setContentText("${state.text} • ETA: ${DeliveryCountdown.format()}")
            if (total > 0) {
                // compute percent complete in 0..100 so progress increases as time passes and stays consistent
                val percentComplete = kotlin.math.max(0, ((total - remaining) * 100) / total)
                builder.setProgress(100, percentComplete, false)
            }
            val notification = builder.build()
            notificationManager.notify(NOTIFICATION_ID, notification)

            // start ETA updater if not already
            if (updateEtaRunnable == null) createAndPostEtaUpdater()

            // watcher: wait for countdown to finish, then proceed to next state
            countdownWatcher = object : Runnable {
                override fun run() {
                    if (!DeliveryCountdown.isRunning) {
                        // countdown finished — advance to next state
                        countdownWatcher?.let { handler?.removeCallbacks(it) }
                        countdownWatcher = null
                        // ensure ETA updater is removed
                        updateEtaRunnable?.let { handler?.removeCallbacks(it) }
                        updateEtaRunnable = null
                        // proceed to next state
                        stateIndex = index + 1
                        processState(stateIndex, totalSeconds)
                    } else {
                        handler?.postDelayed(this, 500)
                    }
                }
            }
            handler?.post(countdownWatcher!!)
            return
        }

        // For non-countdown states: if ORDER_COMPLETE => stop countdown & show final
        if (state == OrderState.ORDER_COMPLETE) {
            DeliveryCountdown.stop()
            val notification = builder.setOngoing(false).setProgress(0, 0, false).build()
            notificationManager.notify(NOTIFICATION_ID, notification)
            // no further states
            updateEtaRunnable?.let { handler?.removeCallbacks(it) }
            updateEtaRunnable = null
            return
        }

        // Regular state: post notification and schedule next state after state's delay
        val notification = builder.build()
        notificationManager.notify(NOTIFICATION_ID, notification)

        handler?.postDelayed({
            stateIndex = index + 1
            processState(stateIndex, totalSeconds)
        }, state.delay)
    }

    // create and post the ETA updater runnable that refreshes the notification every second
    private fun createAndPostEtaUpdater() {
        if (handler == null) handler = Handler(Looper.getMainLooper())
        updateEtaRunnable = object : Runnable {
            override fun run() {
                val total = DeliveryCountdown.totalSeconds
                val remaining = DeliveryCountdown.remainingSeconds

                if (total > 0 && remaining > 0) {
                    val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_launcher_foreground)
                        .setContentTitle("משלוח בדרך")
                        .setContentText("ETA: ${DeliveryCountdown.format()}")
                        .setOngoing(true)
                        // show percent complete in 0..100 so the bar increases consistently
                        .setProgress(100, kotlin.math.max(0, ((total - remaining) * 100) / total), false)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setDefaults(NotificationCompat.DEFAULT_ALL)

                    try {
                        val bmp = BitmapFactory.decodeResource(appContext.resources, R.drawable.cupcake)
                        builder.setLargeIcon(bmp)
                    } catch (_: Throwable) { }

                    notificationManager.notify(NOTIFICATION_ID, builder.build())
                    handler?.postDelayed(this, 1000)
                }
            }
        }
        handler?.post(updateEtaRunnable!!)
    }

    fun isPostPromotionsEnabled(): Boolean {
        return notificationManager.canPostPromotedNotifications()
    }
}