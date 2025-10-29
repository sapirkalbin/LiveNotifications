package com.example.ongoingnotificationoptions
import android.Manifest
import android.content.Intent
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(this, "Notification permission denied; foreground notifications may not appear", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Set global handler to log uncaught exceptions (helps capture crashes that otherwise close the app silently)
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("GlobalExceptionHandler", "Uncaught on thread ${thread.name}", throwable)
            // Let system default handler run afterwards to keep normal crash behavior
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
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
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

                Spacer(Modifier.height(12.dp))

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

                Spacer(Modifier.height(12.dp))

                Button(onClick = {
                    TimerOverlayManager.showOverlay(this@MainActivity)
                }) { Text("Show Overlay Timer") }
            }
        }
    }
}