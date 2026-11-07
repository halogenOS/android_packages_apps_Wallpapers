// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.stillframes

import android.content.res.AssetFileDescriptor
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import java.io.FileOutputStream

/** Returns a file in memory that contains [bytes], to be read from its start. */
internal fun openInMemory(bytes: ByteArray): AssetFileDescriptor {
    val memory = Os.memfd_create("still-frame", OsConstants.MFD_CLOEXEC)
    try {
        // The stream does not close the descriptor, so the file is still open after writing.
        FileOutputStream(memory).write(bytes)
        Os.lseek(memory, 0, OsConstants.SEEK_SET)
        return AssetFileDescriptor(ParcelFileDescriptor.dup(memory), 0, bytes.size.toLong())
    } finally {
        Os.close(memory)
    }
}
