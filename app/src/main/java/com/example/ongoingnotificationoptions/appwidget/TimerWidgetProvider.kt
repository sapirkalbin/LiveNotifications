package com.example.ongoingnotificationoptions.appwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import com.example.ongoingnotificationoptions.R
import com.example.ongoingnotificationoptions.TimerForegroundService

class TimerWidgetProvider : AppWidgetProvider() {

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, widgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.timer_widget_layout)

        // PendingIntent to start/stop service
        val intent = Intent(context, TimerForegroundService::class.java)
        val pendingIntent = PendingIntent.getService(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        views.setOnClickPendingIntent(R.id.widgetButton, pendingIntent)

        // Example static text — can be updated dynamically
        views.setTextViewText(R.id.widgetText, "00:00")

        appWidgetManager.updateAppWidget(widgetId, views)
    }

    companion object {
        fun refreshAllWidgets(context: Context, newText: String) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, TimerWidgetProvider::class.java)
            val views = RemoteViews(context.packageName, R.layout.timer_widget_layout)
            views.setTextViewText(R.id.widgetText, newText)
            manager.updateAppWidget(component, views)
        }
    }
}