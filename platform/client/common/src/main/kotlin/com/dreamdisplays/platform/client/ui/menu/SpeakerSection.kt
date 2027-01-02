// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.api.playback.model.AudioRange
import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.acoustics.LinkedSpeaker
import com.dreamdisplays.platform.client.acoustics.SpeakerPlace
import com.dreamdisplays.platform.client.acoustics.WorldSpeakers
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.ui.ClientMessage
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.shown
import com.dreamdisplays.platform.client.ui.widgets.IconButton
import net.minecraft.client.Minecraft

/**
 * The Speakers section of the Audio tab: every place around the display, with where its speaker is and a
 * button to remove it, or how to set one up. Two places share a line, so the tab fits without scrolling.
 * A linked display can't have speakers, so there the section isn't shown.
 */
class SpeakerSection(private val display: DisplayScreen, private val removeButtons: Map<SpeakerPlace, IconButton>) {
    private val font get() = Minecraft.getInstance().font

    /**
     * Adds the heading and one line for the front and one for the rear places.
     */
    fun appendTo(items: MutableList<ScrollColumn.Item>, nav: MutableList<SectionNav.Entry>, wanted: () -> Boolean) {
        val visible = { wanted() && available() }
        nav += SectionNav.Entry(ClientMessage.UI_ADMIN_DETAIL_SPEAKERS.key, items.size, visible)
        items += ScrollColumn.Item(
            measure = { font.lineHeight + 4 },
            draw = { g, r -> SettingsCards.drawHeading(g, r, ClientMessage.UI_ADMIN_DETAIL_SPEAKERS.component().string) },
            visible = visible,
            exists = ::available,
        )
        items += ScrollColumn.Item(
            measure = { font.lineHeight + 4 },
            draw = { g, r ->
                g.drawText(
                    font, UiText.trim(font, ClientMessage.UI_SPEAKERS_NO_SERVER.component().string, r.w),
                    r.x, r.y + 2, UiTheme.TEXT_SECONDARY, false,
                )
            },
            visible = { visible() && !onServer() },
            exists = { available() && !onServer() },
        )
        items += ScrollColumn.Item(
            measure = { font.lineHeight + 4 },
            draw = { g, r ->
                val text = ClientMessage.UI_SPEAKERS_RANGE.component(display.missingAudioRange() ?: AudioRange.MAX).string
                g.drawText(font, UiText.trim(font, text, r.w), r.x, r.y + 2, UiTheme.TEXT_WARNING, false)
            },
            visible = { visible() && onServer() && display.missingAudioRange() != null },
            exists = { available() && onServer() && display.missingAudioRange() != null },
        )
        for (places in SpeakerPlace.entries.chunked(2)) {
            items += ScrollColumn.Item(
                measure = { UiTheme.ROW_H + PAD },
                draw = { g, r -> drawPlaces(g, r, places) },
                hide = { places.forEach { removeButtons.getValue(it).shown = false } },
                visible = { visible() && onServer() },
                exists = { available() && onServer() },
            )
        }
    }

    /**
     * Asks the server to remove the speaker at [place].
     */
    fun remove(place: SpeakerPlace) {
        speakerAt(place)?.let { WorldSpeakers.current?.remove(it.id) }
    }

    /** Whether Nova Audio is installed here and this display can have speakers. */
    private fun available(): Boolean = WorldSpeakers.current != null && display.canHaveSpeakers

    private fun onServer(): Boolean = WorldSpeakers.current?.isOnServer == true

    private fun speakerAt(place: SpeakerPlace): LinkedSpeaker? =
        WorldSpeakers.current?.ofDisplay(display.uuid)?.firstOrNull { it.place == place }

    private fun drawPlaces(g: GuiGraphicsCompat, r: UiRect, places: List<SpeakerPlace>) {
        val cellW = (r.w - GAP) / 2
        places.forEachIndexed { column, place ->
            drawPlace(g, UiRect(if (column == 0) r.x else r.right - cellW, r.y, cellW, r.h), place)
        }
    }

    private fun drawPlace(g: GuiGraphicsCompat, cell: UiRect, place: SpeakerPlace) {
        g.fill(cell.x, cell.y, cell.right, cell.bottom, UiTheme.ROW_BG)
        val speaker = speakerAt(place)
        val button = removeButtons.getValue(place)
        var right = cell.right - PAD
        if (speaker != null) {
            val size = UiTheme.CONTROL_BUTTON
            button.place(UiRect(right - size, cell.y + (cell.h - size) / 2, size, size))
            right -= size + PAD
        } else {
            button.shown = false
        }
        val y = cell.y + (cell.h - font.lineHeight) / 2 + 1
        val x = cell.x + PAD
        val name = nameOf(place).component().string
        g.drawText(font, UiText.trim(font, name, right - x), x, y, if (speaker != null) UiTheme.TEXT_PRIMARY else UiTheme.TEXT_SECONDARY, false)

        val infoX = x + font.width(name) + PAD + 2
        val info = if (speaker != null) "${speaker.x}, ${speaker.y}, ${speaker.z}" else emptyText(place, right - infoX)
        if (infoX < right) g.drawText(font, UiText.trim(font, info, right - infoX), infoX, y, UiTheme.TEXT_SECONDARY, false)
    }

    /**
     * "Not set up" with the command that sets it up, or only one of them when there is no room for both. The
     * command is left out for players who can't use it.
     */
    private fun emptyText(place: SpeakerPlace, room: Int): String {
        val empty = ClientMessage.UI_SPEAKERS_EMPTY.component().string
        val command = WorldSpeakers.current?.createCommand(place)
            ?.takeIf { display.canChangeAudioRangeHere } ?: return empty
        return listOf("$empty: $command", command, empty).firstOrNull { font.width(it) <= room } ?: empty
    }

    companion object {
        private const val PAD = 6
        private const val GAP = 4

        /**
         * What [place] is called in the menu.
         */
        fun nameOf(place: SpeakerPlace): ClientMessage = when (place) {
            SpeakerPlace.FRONT_LEFT -> ClientMessage.UI_ADMIN_DETAIL_SPEAKER_LEFT
            SpeakerPlace.FRONT_RIGHT -> ClientMessage.UI_ADMIN_DETAIL_SPEAKER_RIGHT
            SpeakerPlace.REAR_LEFT -> ClientMessage.UI_ADMIN_DETAIL_SPEAKER_REAR_LEFT
            SpeakerPlace.REAR_RIGHT -> ClientMessage.UI_ADMIN_DETAIL_SPEAKER_REAR_RIGHT
        }
    }
}
