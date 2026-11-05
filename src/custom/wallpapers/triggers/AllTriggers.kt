// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.triggers

import android.content.Context
import custom.wallpapers.live.Trigger
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.seconds

/** The triggers that set when the wallpapers draw a frame. */
internal object AllTriggers {
    /** On the home and lock screen: a step every minute on the charger, every hour on battery. */
    fun forScreen(context: Context): List<Trigger> =
        listOf(IntervalTrigger(context, onCharger = 60.seconds, onBattery = 1.hours))

    /** In a preview: the motion at the frame rate of the display, in real time. */
    fun forPreview(): List<Trigger> = listOf(DisplayFrameTrigger())
}
