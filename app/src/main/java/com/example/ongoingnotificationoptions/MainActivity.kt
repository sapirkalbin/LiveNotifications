package com.example.ongoingnotificationoptions

import android.Manifest
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import android.app.NotificationManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import com.example.ongoingnotificationoptions.appwidget.TimerWidgetProvider

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(this, "Notification permission denied; foreground notifications may not appear", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Log uncaught exceptions (already present previously)
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("GlobalExceptionHandler", "Uncaught on thread ${thread.name}", throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }

        super.onCreate(savedInstanceState)
        NotificationHelper.createChannel(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (!Settings.canDrawOverlays(this)) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    "package:$packageName".toUri()
                )
            )
        }

        setContent {
            // Bubble allowed state is checked on composition and can be refreshed by user
            val bubbleAllowedState = remember { mutableStateOf<Boolean?>(null) }

            LaunchedEffect(Unit) {
                bubbleAllowedState.value = checkBubblesAllowed()
            }

            Column(
                Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = "Bubble support: ${bubbleAllowedState.value?.toString() ?: "unknown"}")
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        // refresh
                        bubbleAllowedState.value = checkBubblesAllowed()
                        Toast.makeText(this@MainActivity, "Refreshed bubble status", Toast.LENGTH_SHORT).show()
                    }) { Text("Refresh status") }

                    Button(onClick = {
                        openAppNotificationSettings()
                    }) { Text("Open notification settings") }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(onClick = {
                        openChannelNotificationSettings(NotificationHelper.CHANNEL_ID)
                    }) { Text("Open channel settings") }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = {
                    // Pin shortcut to increase bubble reliability (requires user confirmation on some launchers)
                    try {
                        requestPinShortcutFromActivity()
                    } catch (e: Exception) {
                        Log.w("MainActivity", "requestPinShortcutFromActivity failed", e)
                        Toast.makeText(this@MainActivity, "Failed to request pin: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }) { Text("Pin bubble shortcut") }

                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = {
                    // Use startForegroundService on Android O+ when the service will call startForeground()
                    try {
                        ContextCompat.startForegroundService(
                            this@MainActivity,
                            Intent(this@MainActivity, TimerForegroundService::class.java)
                        )
                    } catch (e: Exception) {
                        Log.e("MainActivity", "Failed to start TimerForegroundService", e)
                        Toast.makeText(this@MainActivity, "Error starting service: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }) { Text("Start Foreground Timer") }

                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = {
                    // Bubble notifications require API 30+. Guard the start to avoid runtime issues on older devices.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        try {
                            ContextCompat.startForegroundService(
                                this@MainActivity,
                                Intent(this@MainActivity, TimerBubbleService::class.java)
                            )
                        } catch (e: Exception) {
                            Log.e("MainActivity", "Failed to start TimerBubbleService", e)
                            Toast.makeText(this@MainActivity, "Error starting bubble service: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        Toast.makeText(this@MainActivity, "Bubble API requires Android 11+", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Start Bubble Timer") }

                Spacer(modifier = Modifier.height(12.dp))

                Row {
                    Button(onClick = {
                        TimerOverlayManager.showOverlay(this@MainActivity)
                    }) { Text("Show Overlay Timer") }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(onClick = {
                        TimerOverlayManager.hideOverlay(this@MainActivity)
                    }) { Text("Hide Overlay") }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 🟣 כפתור חדש – לעדכון הווידג׳ט
                Button(onClick = {
                    TimerWidgetProvider.refreshAllWidgets(this@MainActivity, "עודכן עכשיו")
                    Toast.makeText(this@MainActivity, "הווידג׳ט עודכן בהצלחה", Toast.LENGTH_SHORT).show()
                }) {
                    Text("עדכן ווידג׳ט")
                }
            }
        }
    }

    // Returns null for API < R (no concept), otherwise true/false
    private fun checkBubblesAllowed(): Boolean? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val nm = getSystemService(NotificationManager::class.java)
                nm?.areBubblesAllowed() ?: false
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w("MainActivity", "checkBubblesAllowed failed", e)
            null
        }
    }

    private fun openAppNotificationSettings() {
        try {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Log.w("MainActivity", "openAppNotificationSettings failed", e)
            Toast.makeText(this, "Could not open notification settings", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openChannelNotificationSettings(channelId: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            } else {
                // fallback to app notification settings on older devices
                openAppNotificationSettings()
            }
        } catch (e: Exception) {
            Log.w("MainActivity", "openChannelNotificationSettings failed", e)
            Toast.makeText(this, "Could not open channel settings", Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestPinShortcutFromActivity() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            val sm = getSystemService(ShortcutManager::class.java) ?: run {
                Toast.makeText(this, "ShortcutManager unavailable", Toast.LENGTH_SHORT).show()
                return
            }
            val id = "timer_bubble"
            val intent = Intent(this, MainActivity::class.java).apply { action = "com.example.ongoingnotificationoptions.OPEN_TIMER" }
            val shortcut = ShortcutInfo.Builder(this, id)
                .setShortLabel("Timer")
                .setLongLabel("Open timer bubble")
                .setIcon(Icon.createWithResource(this, R.drawable.ic_launcher_foreground))
                .setIntent(intent)
                .build()

            // Request pinned shortcut (may show confirmation UI)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && sm.isRequestPinShortcutSupported) {
                    val requested = sm.requestPinShortcut(shortcut, null)
                    Toast.makeText(this, "Pin shortcut requested: $requested", Toast.LENGTH_SHORT).show()
                    Log.d("MainActivity", "requestPinShortcut returned $requested")
                } else {
                    // If not supported or lower API, add dynamic shortcut instead
                    sm.addDynamicShortcuts(listOf(shortcut))
                    Toast.makeText(this, "Added dynamic shortcut", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.w("MainActivity", "requestPinShortcut failed", e)
                Toast.makeText(this, "requestPinShortcut failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(this, "Shortcuts not supported on this OS", Toast.LENGTH_SHORT).show()
        }
    }
}