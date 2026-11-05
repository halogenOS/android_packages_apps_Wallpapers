// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.live

import kotlin.math.PI

/**
 * The random numbers of mulberry32 as JavaScript computes them, started from the seed for the
 * picture mixed with a salt for each wallpaper. A seed always draws the same picture.
 */
internal class SeededRandom(seed: Int, salt: Int) {
    private var state = seed * KNUTH_MULTIPLIER xor salt

    /** The next number, from 0 up to but not including 1. */
    operator fun invoke(): Double {
        state += 0x6D2B79F5
        var t = (state xor (state ushr 15)) * (1 or state)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        return (t xor (t ushr 14)).toUInt().toDouble() / TWO_TO_32
    }

    /** -1 or 1, each with the same chance. */
    fun nextSign() = if (this() < 0.5) -1.0 else 1.0

    /** An angle in radians, from 0 up to but not including a full turn. */
    fun nextAngle() = TAU * this()

    /**
     * Draws a number that nothing uses. The numbers after it depend on this one, so the order of
     * draws must not change.
     */
    fun skip() {
        this()
    }

    private companion object {
        /** 2^32 divided by the golden ratio, which spreads neighbouring seeds apart. */
        const val KNUTH_MULTIPLIER = 0x9E3779B1.toInt()
        const val TWO_TO_32 = 4294967296.0
        const val TAU = 2 * PI
    }
}
