// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.server.managers

import com.dreamdisplays.platform.server.datatypes.display.DisplayData
import java.util.UUID

/**
 * Display owners' last known player names, stored with each display so the Admin screen,
 * `/display info`, `/display list` and reports still name an owner who is offline (#101).
 *
 * A name is written when a display is created and refreshed whenever its owner joins, which
 * also picks up name changes. Lookups prefer the live name and fall back to the stored one.
 */
object OwnerNames {
    /** Matches the `ownerName` column width. */
    const val MAX_LENGTH: Int = 32

    /**
     * The stored name for [ownerId], from any of their displays, or `null` if none is known.
     */
    fun stored(ownerId: UUID): String? =
        DisplayManager.getDisplays().firstNotNullOfOrNull { d ->
            d.ownerName?.takeIf { d.ownerId == ownerId && it.isNotBlank() }
        }

    /**
     * Records [name] on every display [ownerId] owns and returns the displays that changed,
     * so the caller can save them with its platform's storage.
     */
    fun update(ownerId: UUID, name: String): List<DisplayData> {
        val clean = name.trim().take(MAX_LENGTH).ifBlank { return [] }
        return DisplayManager.getDisplays()
            .filter { it.ownerId == ownerId && !it.virtual && it.ownerName != clean }
            .onEach { it.ownerName = clean }
    }
}
