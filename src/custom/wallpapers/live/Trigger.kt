// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.live

import kotlin.time.Duration

/** Asks for frames while the wallpaper is in view. */
internal interface Trigger {
    /** The wallpaper came into view: from now on, ask [frames] for the frames that fall due. */
    fun start(frames: FrameRequests)

    /** The wallpaper went out of view. Requests for frames stop until the next [start]. */
    fun stop()
}

/** The frames a trigger can ask for. Each draws the picture once. */
internal interface FrameRequests {
    /** Draws the picture with t one step of the wallpaper further. */
    fun step()

    /** Draws the picture with t moved on [by]. */
    fun advance(by: Duration)
}
