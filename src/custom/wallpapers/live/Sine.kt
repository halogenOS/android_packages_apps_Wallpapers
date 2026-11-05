// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.live

import kotlin.math.cos
import kotlin.math.sin

/** The wave amplitude * sin(frequency * x + phase), as the shaders compute it. */
internal data class Sine(val amplitude: Double, val frequency: Double, val phase: Double) {
    fun at(x: Double) = amplitude * sin(frequency * x + phase)

    fun slopeAt(x: Double) = amplitude * frequency * cos(frequency * x + phase)
}
