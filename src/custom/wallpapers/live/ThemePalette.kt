// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.live

import android.R as AndroidR
import android.app.WallpaperColors
import android.content.Context

/**
 * The theme a shader draws in: its brightness, and the tones of the system palettes, null for a
 * shader that draws in fixed colors.
 */
internal data class ThemePalette(val brightness: Brightness, val tones: List<Int>?) {
    companion object {
        /** Number of tones, palettes times shades, in the order [of] reads them. */
        val TONE_COUNT = Palette.entries.size * Shade.entries.size

        /** The theme of [context], with tones only when [definition] takes theme colors. */
        fun of(context: Context, definition: WallpaperDefinition) =
            ThemePalette(
                brightness =
                    if (context.resources.configuration.isNightModeActive) Brightness.DARK
                    else Brightness.LIGHT,
                tones =
                    if (definition.takesThemeColors)
                        Palette.entries.flatMap { palette ->
                            Shade.entries.map { context.getColor(palette.colorOf(it)) }
                        }
                    else null,
            )
    }
}

/** Light or dark theme, with the hint the wallpaper reports and the uLight value of the shaders. */
internal enum class Brightness(val colorHint: Int, val uniform: Float) {
    LIGHT(WallpaperColors.HINT_SUPPORTS_DARK_TEXT, uniform = 1f),
    DARK(WallpaperColors.HINT_SUPPORTS_DARK_THEME, uniform = 0f),
}

/** A shade of a palette, from 0 (white) to 1000 (black), named S0 to S1000 in the shaders. */
internal enum class Shade(level: Int) {
    S0(0),
    S10(10),
    S50(50),
    S100(100),
    S200(200),
    S300(300),
    S400(400),
    S500(500),
    S600(600),
    S700(700),
    S800(800),
    S900(900),
    S1000(1000);

    val shaderName = "S$level"

    /** Index in uTone of this shade, counted from the first shade of its palette. */
    val offset
        get() = ordinal
}

/**
 * A palette of the system theme, named [shaderName] in the shaders. Its tones sit in uTone in the
 * order of [Palette] and, within a palette, of [Shade].
 */
internal enum class Palette(val shaderName: String, private val colors: Map<Shade, Int>) {
    ACCENT1(
        "A1",
        mapOf(
            Shade.S0 to AndroidR.color.system_accent1_0,
            Shade.S10 to AndroidR.color.system_accent1_10,
            Shade.S50 to AndroidR.color.system_accent1_50,
            Shade.S100 to AndroidR.color.system_accent1_100,
            Shade.S200 to AndroidR.color.system_accent1_200,
            Shade.S300 to AndroidR.color.system_accent1_300,
            Shade.S400 to AndroidR.color.system_accent1_400,
            Shade.S500 to AndroidR.color.system_accent1_500,
            Shade.S600 to AndroidR.color.system_accent1_600,
            Shade.S700 to AndroidR.color.system_accent1_700,
            Shade.S800 to AndroidR.color.system_accent1_800,
            Shade.S900 to AndroidR.color.system_accent1_900,
            Shade.S1000 to AndroidR.color.system_accent1_1000,
        ),
    ),
    ACCENT2(
        "A2",
        mapOf(
            Shade.S0 to AndroidR.color.system_accent2_0,
            Shade.S10 to AndroidR.color.system_accent2_10,
            Shade.S50 to AndroidR.color.system_accent2_50,
            Shade.S100 to AndroidR.color.system_accent2_100,
            Shade.S200 to AndroidR.color.system_accent2_200,
            Shade.S300 to AndroidR.color.system_accent2_300,
            Shade.S400 to AndroidR.color.system_accent2_400,
            Shade.S500 to AndroidR.color.system_accent2_500,
            Shade.S600 to AndroidR.color.system_accent2_600,
            Shade.S700 to AndroidR.color.system_accent2_700,
            Shade.S800 to AndroidR.color.system_accent2_800,
            Shade.S900 to AndroidR.color.system_accent2_900,
            Shade.S1000 to AndroidR.color.system_accent2_1000,
        ),
    ),
    NEUTRAL1(
        "N1",
        mapOf(
            Shade.S0 to AndroidR.color.system_neutral1_0,
            Shade.S10 to AndroidR.color.system_neutral1_10,
            Shade.S50 to AndroidR.color.system_neutral1_50,
            Shade.S100 to AndroidR.color.system_neutral1_100,
            Shade.S200 to AndroidR.color.system_neutral1_200,
            Shade.S300 to AndroidR.color.system_neutral1_300,
            Shade.S400 to AndroidR.color.system_neutral1_400,
            Shade.S500 to AndroidR.color.system_neutral1_500,
            Shade.S600 to AndroidR.color.system_neutral1_600,
            Shade.S700 to AndroidR.color.system_neutral1_700,
            Shade.S800 to AndroidR.color.system_neutral1_800,
            Shade.S900 to AndroidR.color.system_neutral1_900,
            Shade.S1000 to AndroidR.color.system_neutral1_1000,
        ),
    );

    init {
        require(colors.keys == Shade.entries.toSet()) { "$name lacks a shade" }
    }

    /** Index in uTone of the first shade of this palette. */
    val offset
        get() = ordinal * Shade.entries.size

    fun colorOf(shade: Shade) = colors.getValue(shade)
}
