// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.ribbon

import custom.wallpapers.R
import custom.wallpapers.live.Argb
import custom.wallpapers.live.BOOT_ANIMATION_BLUE
import custom.wallpapers.live.BOOT_ANIMATION_PALE_BLUE
import custom.wallpapers.live.FixedColors
import custom.wallpapers.live.SeededRandom
import custom.wallpapers.live.ShaderParams
import custom.wallpapers.live.ShaderWallpaperService
import custom.wallpapers.live.Sine
import custom.wallpapers.live.WallpaperDefinition
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sign
import kotlin.time.Duration.Companion.seconds

/** A twisting glass ribbon flows through the screen. */
internal object Ribbon : WallpaperDefinition {
    override val shaderSources = listOf(R.raw.ribbon)
    override val takesThemeColors = true
    override val stepLength = 0.12.seconds
    override val colors =
        FixedColors(
            primary = BOOT_ANIMATION_BLUE,
            secondary = Argb(0xFF005C9E),
            tertiary = BOOT_ANIMATION_PALE_BLUE,
        )

    override fun params(seed: Int) = ribbonParams(seed).toShaderParams()
}

class RibbonWallpaper : ShaderWallpaperService(Ribbon)

// The band crosses the turn at a slope of at least STEEP. Where its course runs upright there, the
// whole course leans, so the band runs along the diagonal on both sides of the turn and does not
// bend back down after it.
private const val STEEP = 1.6

// The share of grid cells far from the band that have a speck of dust.
private const val FAR_DUST_SHARE = 0.08

/** The centre line of a band at t = 0, as centre() in ribbon.agsl computes it. */
private data class Course(val offset: Double, val lean: Double, val swing: Sine, val ripple: Sine) {
    fun centreAt(y: Double) = offset + lean * y + swing.at(y) + ripple.at(y)

    fun slopeAt(y: Double) = lean + swing.slopeAt(y) + ripple.slopeAt(y)

    /** The course leaned by [tilt] more, around height [y], so its centre there is not moved. */
    fun leanedAround(y: Double, tilt: Double) = copy(offset = offset - tilt * y, lean = lean + tilt)
}

/** How wide a band is: [base], varied along the band by a sine of [variation] times the base. */
private data class Width(
    val base: Double,
    val frequency: Double,
    val phase: Double,
    val variation: Double,
)

private data class Band(val course: Course, val width: Width)

/** Where the main band turns over, and how narrow it gets there. */
private data class Turn(val y: Double, val narrowest: Double, val crossingSlope: Double)

/** The fine line of light that winds around the main band. */
private data class FineLine(val path: Sine, val flowPhase: Double)

private data class RibbonPicture(
    val main: Band,
    val threadSeeds: List<Double>,
    val back: Band,
    val farBlur: Double,
    val turn: Turn,
    val fineLine: FineLine,
    val dustOffsetX: Double,
    val dustOffsetY: Double,
) {
    /** The rows of uP as ribbon.agsl reads them. */
    fun toShaderParams() =
        ShaderParams().apply {
            setBand(firstRow = 0, main)
            val (s0, s1, s2, s3) = threadSeeds
            setRow(3, s0, s1, s2, s3)
            setBand(firstRow = 4, back)
            setRow(7, turn.y, turn.narrowest, 0.0, turn.crossingSlope)
            fineLine.path.run { setRow(8, amplitude, frequency, phase, fineLine.flowPhase) }
            setRow(9, dustOffsetX, dustOffsetY, FAR_DUST_SHARE, 0.0)
            setRow(10, 0.0, farBlur, 0.0, 0.0)
        }
}

private fun ShaderParams.setBand(firstRow: Int, band: Band) {
    band.course.run {
        setRow(firstRow, offset, lean, swing.amplitude, swing.frequency)
        setRow(firstRow + 1, swing.phase, ripple.amplitude, ripple.frequency, ripple.phase)
    }
    band.width.run { setRow(firstRow + 2, base, frequency, phase, variation) }
}

// The random numbers are drawn in the order the arguments are written. Another order changes the
// picture of every seed.
private fun ribbonParams(seed: Int): RibbonPicture {
    val r = SeededRandom(seed, salt = 0x51)
    val side = r.nextSign()
    val course =
        Course(
            offset = side * (0.02 + 0.08 * r()),
            lean = -side * (0.08 + 0.14 * r()),
            swing =
                Sine(
                    amplitude = 0.13 + 0.10 * r(),
                    frequency = 1.3 + 1.2 * r(),
                    phase = r.nextAngle(),
                ),
            ripple =
                Sine(
                    amplitude = 0.03 + 0.05 * r(),
                    frequency = 2.6 + 1.6 * r(),
                    phase = r.nextAngle(),
                ),
        )
    val width =
        Width(
            base = 0.85 * (0.20 + 0.07 * r()),
            frequency = 1.0 + 1.6 * r(),
            phase = r.nextAngle(),
            variation = 0.15 + 0.20 * r(),
        )
    val threadSeeds = List(4) { 100 * r() }
    val back =
        Band(
            Course(
                offset = -side * (0.14 + 0.14 * r()),
                lean = side * (0.05 + 0.15 * r()),
                swing =
                    Sine(
                        amplitude = 0.08 + 0.10 * r(),
                        frequency = 1.6 + 1.4 * r(),
                        phase = r.nextAngle(),
                    ),
                ripple =
                    Sine(
                        amplitude = 0.02 + 0.04 * r(),
                        frequency = 3.0 + 2.0 * r(),
                        phase = r.nextAngle(),
                    ),
            ),
            Width(
                base = 0.07 + 0.04 * r(),
                frequency = 1.5 + 2.0 * r(),
                phase = r.nextAngle(),
                variation = 0.3,
            ),
        )
    val farBlur = 0.03 + 0.02 * r()

    // Six candidate heights for the turn are drawn at random. The turn goes to the one where the
    // band crosses the screen most steeply and still runs near the middle, so both halves continue
    // one diagonal. A turn on an upright stretch pinches the band into two V shapes.
    fun turnScore(y: Double) = abs(course.slopeAt(y)) - 0.8 * abs(course.centreAt(y))
    val turnY = List(6) { -0.45 + 0.6 * r() }.maxBy(::turnScore)
    r.skip()
    val narrowest = 0.12 + 0.06 * r()

    val slope = course.slopeAt(turnY)
    val tilt = sign(if (slope != 0.0) slope else side) * max(0.0, STEEP - abs(slope))
    return RibbonPicture(
        main = Band(course.leanedAround(turnY, tilt), width),
        threadSeeds = threadSeeds,
        back = back,
        farBlur = farBlur,
        turn = Turn(turnY, narrowest, crossingSlope = max(STEEP, abs(slope))),
        fineLine =
            FineLine(
                path =
                    Sine(
                        amplitude = 0.30 + 0.12 * r(),
                        frequency = 1.1 + 0.7 * r(),
                        phase = r.nextAngle(),
                    ),
                flowPhase = r.nextAngle(),
            ),
        dustOffsetX = 10 * r(),
        dustOffsetY = 10 * r(),
    )
}
