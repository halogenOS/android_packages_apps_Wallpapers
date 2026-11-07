// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.live

import android.app.WallpaperColors
import android.content.res.Resources
import android.graphics.Color
import kotlin.time.Duration

/** One wallpaper drawn by a shader, as [ShaderWallpaperService] shows it. */
internal interface WallpaperDefinition {
    /**
     * Raw resources with the text of the shader, which follows the shared text of common.agsl:
     * first the shared libraries it uses, then its own text.
     */
    val shaderSources: List<Int>

    /**
     * Whether the shader draws in the tones of the system theme. Only such a shader gets uTone and
     * the text of theme.agsl, and only its picture follows a change of the theme colors.
     */
    val takesThemeColors: Boolean

    /** How far t moves on with each step asked for by a trigger. */
    val stepLength: Duration

    /** The colors reported to the system theme, the same on every boot. */
    val colors: FixedColors

    /** The uP uniform of the picture for [seed]. */
    fun params(seed: Int): ShaderParams

    /** Declarations with values from Kotlin for this shader, beyond those of every shader. */
    fun declarations(resources: Resources): List<ShaderDeclaration> = emptyList()
}

/** Three colors reported to the system theme. */
internal data class FixedColors(val primary: Argb, val secondary: Argb, val tertiary: Argb) {
    fun toWallpaperColors(brightness: Brightness) =
        WallpaperColors(
            primary.toColor(),
            secondary.toColor(),
            tertiary.toColor(),
            brightness.colorHint,
        )
}

/** An opaque or translucent color written as 0xAARRGGBB. */
@JvmInline
internal value class Argb(private val bits: Long) {
    init {
        require(bits in 0..0xFFFFFFFF) { "0x${bits.toString(16)} is not a 32-bit color" }
    }

    // The 32 bits of the color, as android.graphics.Color packs them into an Int.
    fun toColor(): Color = Color.valueOf(bits.toInt())
}

/** The blue of the ribbon in the boot animation. */
internal val BOOT_ANIMATION_BLUE = Argb(0xFF00B4E7)

/** The pale blue of the ribbon in the boot animation. */
internal val BOOT_ANIMATION_PALE_BLUE = Argb(0xFFC8E6FF)
