// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.stillframes

import android.content.ClipDescription
import android.content.ContentProvider
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.res.AssetFileDescriptor
import android.content.res.Configuration
import android.database.Cursor
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.util.Log
import android.util.Size
import android.view.Display
import custom.wallpapers.live.ThemePalette
import java.io.FileNotFoundException
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max

/**
 * Returns one still frame of each wallpaper of this app as a PNG image, so that a wallpaper picker
 * can show the wallpaper without running it. A frame is drawn at the size in
 * [ContentResolver.EXTRA_SIZE] and in the theme in use, once for each size until the theme changes.
 * The frames can only be read.
 */
class StillFrameProvider : ContentProvider() {
    private val pngs = ConcurrentHashMap<StillFrame, ByteArray>()

    override fun onCreate() = true

    // A new theme color and a switch between light and dark theme arrive as configuration changes.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        pngs.clear()
    }

    override fun openTypedAssetFile(
        uri: Uri,
        mimeTypeFilter: String,
        opts: Bundle?,
        signal: CancellationSignal?,
    ): AssetFileDescriptor {
        val context = requireContext()
        val wallpaper =
            StillFrameWallpaper.at(context, uri)
                ?: throw FileNotFoundException("No still frame at $uri")
        if (!ClipDescription.compareMimeTypes(PNG_TYPE, mimeTypeFilter)) {
            throw FileNotFoundException("The still frame at $uri is $PNG_TYPE, not $mimeTypeFilter")
        }
        val size =
            opts
                ?.getParcelable(ContentResolver.EXTRA_SIZE, Point::class.java)
                ?.let { Size(it.x, it.y) }
                ?.takeIf { it.isWithinDisplay(context) }
                ?: throw FileNotFoundException(
                    "The still frame at $uri needs a size within the display in EXTRA_SIZE"
                )
        val frame = StillFrame(wallpaper, size, ThemePalette.of(context, wallpaper.definition))
        signal?.throwIfCanceled()
        return try {
            openInMemory(pngs.getOrPut(frame) { frame.drawPng(context) })
        } catch (e: Exception) {
            Log.e(TAG, "Could not draw $frame", e)
            throw FileNotFoundException("Could not draw the still frame at $uri").apply {
                initCause(e)
            }
        }
    }

    override fun getType(uri: Uri) = StillFrameWallpaper.at(requireContext(), uri)?.let { PNG_TYPE }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor = throw UnsupportedOperationException(FILES_ONLY)

    override fun insert(uri: Uri, values: ContentValues?): Uri =
        throw UnsupportedOperationException(FILES_ONLY)

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<String>?,
    ): Int = throw UnsupportedOperationException(FILES_ONLY)

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException(FILES_ONLY)

    /** Whether both sides are positive and at most the longest side of the default display. */
    private fun Size.isWithinDisplay(context: Context): Boolean {
        val display =
            checkNotNull(
                context
                    .getSystemService(DisplayManager::class.java)
                    .getDisplay(Display.DEFAULT_DISPLAY)
            ) {
                "There is no default display to size the still frame for"
            }
        val longestSide = display.mode.run { max(physicalWidth, physicalHeight) }
        return width in 1..longestSide && height in 1..longestSide
    }

    private companion object {
        const val TAG = "StillFrameProvider"

        const val PNG_TYPE = "image/png"

        const val FILES_ONLY = "Still frames can only be read as files"
    }
}
