// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.live

import android.content.Context
import kotlin.time.Duration

/** The picture an engine shows: the seed chosen for this boot, and t, the time of the motion. */
internal class PictureState private constructor(val seed: Int, t: Duration) {
    var t = t
        private set

    fun advance(by: Duration) {
        t += by
    }

    /** A picture of its own, starting at the t of this one. */
    fun copy() = PictureState(seed, t)

    companion object {
        private var onScreens: PictureState? = null

        /**
         * The picture on the home and lock screen, one for the whole process. Each engine created
         * later in the boot continues it instead of starting again at t = 0.
         */
        fun onScreens(context: Context) = onScreens ?: atStart(context).also { onScreens = it }

        /** The picture of this boot as it starts, at t = 0. */
        fun atStart(context: Context) = PictureState(BootSeed.read(context), Duration.ZERO)
    }
}
