package com.example.ongoingnotificationoptions

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Simple singleton countdown manager using a Handler so Compose can observe the remainingSeconds
 * via the mutableStateOf-backed property. No external coroutine dependency required.
 */
object DeliveryCountdown {
    // total seconds configured when start() is called. Used by notification progress bar.
    var totalSeconds by mutableIntStateOf(0)
        private set

    // remaining seconds (Compose observes this mutable state)
    var remainingSeconds by mutableIntStateOf(0)
        private set

    var isRunning by mutableStateOf(false)
        private set

    private val handler = Handler(Looper.getMainLooper())
    private var runnable: Runnable? = null

    fun start(totalSeconds: Int) {
        stop()
        this.totalSeconds = totalSeconds
        remainingSeconds = totalSeconds
        isRunning = true
        runnable = object : Runnable {
            override fun run() {
                if (remainingSeconds > 0) {
                    remainingSeconds = remainingSeconds - 1
                    handler.postDelayed(this, 1000)
                } else {
                    isRunning = false
                    runnable = null
                }
            }
        }
        handler.post(runnable!!)
    }

    fun stop() {
        runnable?.let { handler.removeCallbacks(it) }
        runnable = null
        isRunning = false
        remainingSeconds = 0
        totalSeconds = 0
    }

    fun format(): String {
        val m = remainingSeconds / 60
        val s = remainingSeconds % 60
        return String.format(Locale.getDefault(), "%02d:%02d", m, s)
    }
}
