package com.example.ongoingnotificationoptions

import androidx.core.graphics.drawable.IconCompat
import android.app.PendingIntent
import android.app.Service
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.Person

@RequiresApi(Build.VERSION_CODES.R)
class TimerBubbleService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("TimerBubbleService", "onStartCommand called")
        try {
            val nm = getSystemService(NotificationManager::class.java)
            val allowed = nm?.areBubblesAllowed() ?: false
            Log.d("TimerBubbleService", "areBubblesAllowed=$allowed")
            if (!allowed) {
                Log.w("TimerBubbleService", "Bubbles are not allowed by system or user settings. Check notification settings and launcher support.")
            }
        } catch (e: Exception) {
            Log.w("TimerBubbleService", "Could not check areBubblesAllowed", e)
        }

        return try {
            ensureBubbleShortcut()

            val bubbleIntent = Intent(this, MainActivity::class.java).apply {
                action = "com.example.ongoingnotificationoptions.OPEN_TIMER"
            }
            val bubblePendingIntent = PendingIntent.getActivity(
                this, 0, bubbleIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Create a Person and MessagingStyle to make this notification look like a conversation
            val person = Person.Builder()
                .setName("Timer")
                .setIcon(IconCompat.createWithResource(this, R.drawable.ic_launcher_foreground))
                .build()

            val messagingStyle = NotificationCompat.MessagingStyle(person)
                .setConversationTitle("Timer")
                .addMessage("Timer started", System.currentTimeMillis(), person)

            val notification = NotificationCompat.Builder(this, NotificationHelper.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Bubble Timer")
                .setContentIntent(bubblePendingIntent)
                .setShortcutId("timer_bubble")
                .setStyle(messagingStyle)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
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

    private fun ensureBubbleShortcut() {
        try {
            val sm = getSystemService(ShortcutManager::class.java) ?: return
            val id = "timer_bubble"
            val exists = sm.dynamicShortcuts.any { it.id == id } || sm.pinnedShortcuts.any { it.id == id }
            if (!exists) {
                val intent = Intent(this, MainActivity::class.java).apply {
                    action = "com.example.ongoingnotificationoptions.OPEN_TIMER"
                }
                val shortcut = ShortcutInfo.Builder(this, id)
                    .setShortLabel("Timer")
                    .setLongLabel("Open timer bubble")
                    .setIcon(Icon.createWithResource(this, R.drawable.ic_launcher_foreground))
                    .setIntent(intent)
                    .build()
                sm.addDynamicShortcuts(listOf(shortcut))

                // If the launcher supports pinning shortcuts, request the user to pin it to increase bubble reliability
                try {
                    if (sm.isRequestPinShortcutSupported) {
                        val pinned = sm.requestPinShortcut(shortcut, null)
                        Log.d("TimerBubbleService", "Requested pin shortcut result=$pinned")
                    }
                } catch (e: Exception) {
                    Log.w("TimerBubbleService", "requestPinShortcut failed", e)
                }
            }
        } catch (e: Exception) {
            Log.w("TimerBubbleService", "Failed to create bubble shortcut", e)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}