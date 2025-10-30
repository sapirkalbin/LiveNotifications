package com.example.ongoingnotificationoptions.appwidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class TimerWidgetUpdateWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, TimerWidgetProvider::class.java)
        val widgetIds = manager.getAppWidgetIds(component)

        for (id in widgetIds) {
            TimerWidgetProvider.refreshAllWidgets(context, "Updated Time")
        }
        return Result.success()
    }
}