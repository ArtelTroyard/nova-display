// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.platform.client.ui.ClientMessage

/**
 * The tabs of the display menu, in the order they are drawn (#122).
 *
 * - [PLAYBACK]: the video player and search, plus the basics: Loop and Quality (volume sits on
 *   the player's own controls).
 * - [QUEUE]: the Up next list (remove, Skip).
 * - [ACCESS]: Playback mode, Access, and the Sync Group.
 * - [AUDIO]: 3D audio, Audio range, the display's speakers and the planned audio features.
 * - [ADVANCED]: Brightness and Powered.
 * - [MODERATION]: the owner's actions on this display (Report, Delete); shown as "Owner".
 * - [COMING_SOON]: planned features that aren't built yet.
 */
enum class MenuTab(val label: ClientMessage) {
    PLAYBACK(ClientMessage.UI_TAB_PLAYBACK),
    QUEUE(ClientMessage.UI_TAB_QUEUE),
    ACCESS(ClientMessage.UI_TAB_ACCESS),
    AUDIO(ClientMessage.UI_SECTION_AUDIO),
    ADVANCED(ClientMessage.UI_TAB_ADVANCED),
    MODERATION(ClientMessage.UI_TAB_MODERATION),
    COMING_SOON(ClientMessage.UI_TAB_COMING_SOON),
}
