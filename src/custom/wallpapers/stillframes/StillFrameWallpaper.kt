// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.stillframes

import android.content.Context
import android.net.Uri
import custom.wallpapers.R
import custom.wallpapers.live.WallpaperDefinition
import custom.wallpapers.prism.Prism
import custom.wallpapers.ribbon.Ribbon
import custom.wallpapers.strata.Strata
import custom.wallpapers.valence.Valence

/** A wallpaper of this app that has a still frame at the content URI in the string [uriRes]. */
internal enum class StillFrameWallpaper(
    private val uriRes: Int,
    val definition: WallpaperDefinition,
) {
    RIBBON(R.string.still_frame_ribbon, Ribbon),
    PRISM(R.string.still_frame_prism, Prism),
    STRATA(R.string.still_frame_strata, Strata),
    VALENCE(R.string.still_frame_valence, Valence);

    companion object {
        /** The wallpaper that has the still frame at [uri], or null when there is none. */
        fun at(context: Context, uri: Uri) =
            entries.find { Uri.parse(context.getString(it.uriRes)) == uri }
    }
}
