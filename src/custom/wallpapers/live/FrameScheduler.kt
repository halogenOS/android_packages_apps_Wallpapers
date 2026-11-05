// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.live

import kotlin.time.Duration

/** Runs the triggers while the wallpaper is in view, and moves t on for each frame they ask for. */
internal class FrameScheduler(
    private val triggers: List<Trigger>,
    private val picture: PictureState,
    private val stepLength: Duration,
    private val draw: () -> Unit,
) {
    private val requests =
        object : FrameRequests {
            override fun step() = advance(stepLength)

            override fun advance(by: Duration) {
                picture.advance(by)
                draw()
            }
        }

    /** Whether the wallpaper is in view. The triggers run while it is. */
    var inView = false
        set(value) {
            if (value == field) return
            field = value
            if (value) triggers.forEach { it.start(requests) } else triggers.forEach(Trigger::stop)
        }
}
