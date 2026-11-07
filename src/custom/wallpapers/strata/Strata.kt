// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.strata

import custom.wallpapers.R
import custom.wallpapers.live.Argb
import custom.wallpapers.live.BOOT_ANIMATION_BLUE
import custom.wallpapers.live.FixedColors
import custom.wallpapers.live.SeededRandom
import custom.wallpapers.live.ShaderParams
import custom.wallpapers.live.ShaderWallpaperService
import custom.wallpapers.live.Sine
import custom.wallpapers.live.WallpaperDefinition
import kotlin.time.Duration.Companion.seconds

/** Six glass waves stack up below the clock, each bending the view of the waves behind it. */
internal object Strata : WallpaperDefinition {
    override val shaderSources = listOf(R.raw.strata)
    override val takesThemeColors = true
    override val stepLength = 0.3.seconds
    override val colors =
        FixedColors(
            primary = BOOT_ANIMATION_BLUE,
            secondary = Argb(0xFF0068AA),
            tertiary = Argb(0xFF6EC4F0),
        )

    override fun params(seed: Int) = strataParams(seed).toShaderParams()
}

class StrataWallpaper : ShaderWallpaperService(Strata)

/**
 * One glass wave: its crest at [base] plus a long [swell] and a short [ripple] across the screen,
 * both moving at [drift], and tilted by [tilt]. [streak] varies its streak and opacity.
 */
private data class Wave(
    val base: Double,
    val swell: Sine,
    val ripple: Sine,
    val drift: Double,
    val tilt: Double,
    val streak: Double,
)

/** The glow behind the waves: its x and its strength. */
private data class Glow(val x: Double, val strength: Double)

/** The waves from the front one to the back one, and the glow behind them. */
private data class StrataPicture(val waves: List<Wave>, val glow: Glow) {
    /** The rows of uP as strata.agsl reads them. */
    fun toShaderParams() =
        ShaderParams().apply {
            waves.forEachIndexed { j, wave ->
                wave.run {
                    setRow(j, base, swell.amplitude, swell.frequency, swell.phase)
                    setRow(6 + j, ripple.amplitude, ripple.frequency, ripple.phase, drift)
                    setRow(12 + j, tilt, streak, 0.0, 0.0)
                }
            }
            setRow(18, glow.x, glow.strength, 0.0, 0.0)
        }
}

// The random numbers are drawn in the order the arguments are written. Another order changes the
// picture of every seed.
private fun strataParams(seed: Int): StrataPicture {
    val r = SeededRandom(seed, salt = 0x3C)
    val waves =
        List(6) { j ->
            val base = -0.62 + j * 0.165 + (r() - 0.5) * 0.05
            val amplitudeScale = 1 - 0.55 * j / 5
            val frequencyScale = 1 + 0.8 * j / 5
            Wave(
                base = base,
                swell =
                    Sine(
                        amplitude = (0.04 + 0.07 * r()) * amplitudeScale,
                        frequency = (2.5 + 4.0 * r()) * frequencyScale,
                        phase = r.nextAngle(),
                    ),
                ripple =
                    Sine(
                        amplitude = (0.01 + 0.03 * r()) * amplitudeScale,
                        frequency = (6.0 + 6.0 * r()) * frequencyScale,
                        phase = r.nextAngle(),
                    ),
                drift = (0.07 - 0.009 * j) * (0.6 + 0.8 * r()),
                tilt = (r() - 0.5) * 0.3,
                streak = r(),
            )
        }
    return StrataPicture(waves, Glow(x = (r() - 0.5) * 0.5, strength = 0.6 + 0.4 * r()))
}
