package com.example.ongoingnotificationoptions.appwidget

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object WidgetScheduler {

    fun scheduleWidgetUpdates(context: Context) {
        val request = PeriodicWorkRequestBuilder<TimerWidgetUpdateWorker>(1, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "widget_timer_updates",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}