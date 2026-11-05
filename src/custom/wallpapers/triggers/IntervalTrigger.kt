// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.triggers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import custom.wallpapers.live.FrameRequests
import custom.wallpapers.live.Trigger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Asks for one step once an interval has passed since the last one: [onCharger] while the charger
 * is plugged in, [onBattery] otherwise. A step that falls due out of view is taken as soon as the
 * wallpaper comes into view.
 */
internal class IntervalTrigger(
    private val context: Context,
    private val onCharger: Duration,
    private val onBattery: Duration,
) : Trigger {
    private val handler = Handler(Looper.getMainLooper())
    private val takeStep = Runnable { step() }

    // The frame drawn when the wallpaper appears counts as the first step.
    private var lastStep = now()
    private var plugged = false
    private var frames: FrameRequests? = null

    private val powerReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.isPlugged == plugged) return
                plugged = intent.isPlugged
                scheduleNext()
            }
        }

    override fun start(frames: FrameRequests) {
        this.frames = frames
        val battery = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        context.registerReceiver(powerReceiver, battery, Context.RECEIVER_NOT_EXPORTED)?.let {
            plugged = it.isPlugged
        }
        scheduleNext()
    }

    override fun stop() {
        if (frames == null) return
        frames = null
        handler.removeCallbacks(takeStep)
        context.unregisterReceiver(powerReceiver)
    }

    private fun scheduleNext() {
        handler.removeCallbacks(takeStep)
        val interval = if (plugged) onCharger else onBattery
        val wait = (lastStep + interval - now()).coerceAtLeast(Duration.ZERO)
        handler.postDelayed(takeStep, wait.inWholeMilliseconds)
    }

    private fun step() {
        lastStep = now()
        frames?.step()
        scheduleNext()
    }
}

private val Intent.isPlugged
    get() = getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0

// Counts deep sleep too, so an hour on battery is an hour of the clock.
private fun now() = SystemClock.elapsedRealtime().milliseconds
