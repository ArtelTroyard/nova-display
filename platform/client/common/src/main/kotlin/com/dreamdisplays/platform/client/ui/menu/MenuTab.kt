// Nova Display: written for the 2.0 rework by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.platform.client.ui.ClientMessage

/**
 * The tabs of the display menu, in the order they are drawn.
 *
 * - [PLAYBACK]: the video preview, search and suggestions, plus the per-display video and audio
 *   rows (Quality, Brightness, Loop, Powered, 3D audio, Audio range).
 * - [ACCESS]: Playback mode and Access.
 * - [ADVANCED]: the Queue list (remove, Skip) and the Sync Group (Remove sync).
 * - [MODERATION]: Report and Delete, as labeled rows instead of two bare icons in a corner.
 */
enum class MenuTab(val label: ClientMessage) {
    PLAYBACK(ClientMessage.UI_TAB_PLAYBACK),
    ACCESS(ClientMessage.UI_TAB_ACCESS),
    ADVANCED(ClientMessage.UI_TAB_ADVANCED),
    MODERATION(ClientMessage.UI_TAB_MODERATION),
}
