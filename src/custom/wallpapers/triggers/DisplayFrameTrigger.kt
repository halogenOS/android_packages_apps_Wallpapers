// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.triggers

import android.view.Choreographer
import custom.wallpapers.live.FrameRequests
import custom.wallpapers.live.Trigger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds

/** Asks for a frame on every frame of the display, with t moving on in real time. */
internal class DisplayFrameTrigger : Trigger {
    private val choreographer = Choreographer.getInstance()
    private var frames: FrameRequests? = null
    private var lastFrameTime: Duration? = null

    private val onFrame =
        object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                val frameTime = frameTimeNanos.nanoseconds
                lastFrameTime?.let { frames?.advance(frameTime - it) }
                lastFrameTime = frameTime
                choreographer.postFrameCallback(this)
            }
        }

    override fun start(frames: FrameRequests) {
        this.frames = frames
        lastFrameTime = null
        choreographer.postFrameCallback(onFrame)
    }

    override fun stop() {
        choreographer.removeFrameCallback(onFrame)
        frames = null
    }
}
