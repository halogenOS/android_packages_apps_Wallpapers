// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.logo

import custom.wallpapers.live.Argb
import custom.wallpapers.live.BOOT_ANIMATION_BLUE
import custom.wallpapers.live.BOOT_ANIMATION_PALE_BLUE
import custom.wallpapers.live.FixedColors
import custom.wallpapers.live.ShaderParams
import kotlin.math.cos
import kotlin.math.sin

/** A place on the screen, in the units of frag() in common.agsl. */
internal data class Point(val x: Double, val y: Double)

/** The colors a wallpaper of the glass logo reports to the system theme. */
internal val LOGO_COLORS =
    FixedColors(
        primary = BOOT_ANIMATION_BLUE,
        secondary = Argb(0xFF005496),
        tertiary = BOOT_ANIMATION_PALE_BLUE,
    )

/** The glass used by a slab, as logo.agsl reads it: the accent or the pale triangle of the logo. */
internal enum class Glass(val uniform: Double) {
    ACCENT(0.0),
    PALE(1.0),
}

/** A glass slab shaped like a triangle of the logo, as slab() in logo.agsl draws it. */
internal data class Slab(
    val x: Double,
    val y: Double,
    val size: Double,
    val rotation: Double,
    val glass: Glass,
    val blur: Double,
    val opacity: Double,
)

/** A slab with the phase that sets when it drifts and turns. */
internal data class MovingSlab(val slab: Slab, val phase: Double)

/** Writes [moving] into the rows [shapeRow] and [glassRow] of uP, which slab() reads as G and A. */
internal fun ShaderParams.setSlab(shapeRow: Int, glassRow: Int, moving: MovingSlab) {
    moving.slab.run {
        setRow(shapeRow, x, y, size, rotation)
        setRow(glassRow, glass.uniform, blur, opacity, moving.phase)
    }
}

/**
 * The two triangles of the logo, sharp and opaque. They overlap like the boot logo: each sits 5 %
 * of the size off the centre of the logo.
 */
internal data class LogoSlabs(val accent: Slab, val pale: Slab) {
    fun toList() = listOf(accent, pale)

    companion object {
        fun around(centre: Point, size: Double, rotation: Double): LogoSlabs {
            val offsetX = cos(rotation) * 0.05 * size
            val offsetY = sin(rotation) * 0.05 * size
            fun slab(sign: Int, glass: Glass) =
                Slab(
                    x = centre.x + sign * offsetX,
                    y = centre.y + sign * offsetY,
                    size = size,
                    rotation = rotation,
                    glass = glass,
                    blur = 0.0,
                    opacity = 1.0,
                )
            return LogoSlabs(accent = slab(1, Glass.ACCENT), pale = slab(-1, Glass.PALE))
        }
    }
}
