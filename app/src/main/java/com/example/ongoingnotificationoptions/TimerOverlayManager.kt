package com.example.ongoingnotificationoptions

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp

object TimerOverlayManager {
    private var composeView: ComposeView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var endTime = System.currentTimeMillis() + 60 * 60 * 1000L

    fun showOverlay(context: Context) {
        // Use applicationContext to avoid tying the overlay to a specific Activity window token
        val appCtx = context.applicationContext
        if (!Settings.canDrawOverlays(appCtx) || composeView != null) return

        composeView = ComposeView(appCtx).apply {
            setContent {
                var remainingTime by remember { mutableStateOf(3600L) }

                LaunchedEffect(Unit) {
                    while (remainingTime > 0) {
                        kotlinx.coroutines.delay(1000)
                        remainingTime--
                    }
                }

                val minutes = remainingTime / 60
                val seconds = remainingTime % 60

                Box(
                    Modifier
                        .background(Color(0xAA000000), RoundedCornerShape(8.dp))
                        .padding(16.dp)
                ) {
                    Text(text = "Overlay Timer: %02d:%02d".format(minutes, seconds), color = Color.White)
                }
            }
        }

        val windowManager = appCtx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        try {
            windowManager.addView(composeView, params)
        } catch (e: Exception) {
            // Log/ignore if addView fails (e.g., bad token)
        }
    }

    fun hideOverlay(context: Context) {
        val appCtx = context.applicationContext
        val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        val view = composeView ?: return
        try {
            wm.removeView(view)
        } catch (e: Exception) {
            try {
                wm.removeViewImmediate(view)
            } catch (ex: Exception) {
                // ignore
            }
        } finally {
            composeView = null
        }
    }
}