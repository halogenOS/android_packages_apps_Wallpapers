// SPDX-FileCopyrightText: The halogenOS Project
// SPDX-License-Identifier: Apache-2.0

package custom.wallpapers.live

import android.content.Context
import android.provider.Settings

/**
 * The seed for this boot: the boot count, within [SEED_RANGE]. The count stays the same for the
 * whole boot, so a process started again later in the boot draws the same picture.
 */
internal object BootSeed {
    fun read(context: Context): Int {
        // Missing means no boot counted yet, as PowerManagerService reads it before counting one.
        val bootCount =
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)
        return bootCount.mod(SEED_RANGE)
    }
}

/** Seeds have up to six digits. */
private const val SEED_RANGE = 1_000_000
