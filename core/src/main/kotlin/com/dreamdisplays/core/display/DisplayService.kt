package com.dreamdisplays.core.display

import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.api.display.event.DisplayEvent
import com.dreamdisplays.api.display.model.DisplayInfo
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.settings.DisplaySettings

/**
 * Public display registry and command surface; forwards mutations
 * to the authoritative side.
 */
interface DisplayService {
    /**
     * @return the latest known display snapshot for [id], or `null` when
     * absent.
     */
    fun getDisplay(id: DisplayId): DisplayInfo?

    /**
     * @return all displays currently visible to this service.
     */
    fun listDisplays(): List<DisplayInfo>

    /**
     * Replaces client-local or server-authoritative settings for [id],
     * depending on implementation side.
     */
    fun updateSettings(id: DisplayId, settings: DisplaySettings)

    /**
     * Requests a server-authoritative video change for [id],
     * optionally with the audio-track [lang].
     */
    fun setUrl(id: DisplayId, url: String?, lang: String? = null)

    /**
     * Sets who may use [id] (owner / admin); the server validates
     * and echoes the new level.
     */
    fun setAccess(id: DisplayId, access: DisplayAccess)

    /**
     * Requests that [id] replay its video from the start instead of stopping at the end; the
     * server validates and echoes the new state.
     */
    fun setLoop(id: DisplayId, loop: Boolean)

    /**
     * Requests that [id] be turned on or off without losing its playback position.
     */
    fun setPowered(id: DisplayId, powered: Boolean)

    /**
     * Requests [id]'s max audible distance in blocks, or `null` for each viewer's own default.
     */
    fun setAudioRange(id: DisplayId, range: Int?)

    /**
     * Requests that [url] / [lang] be appended to [id]'s queue instead of played now.
     */
    fun queueAdd(id: DisplayId, url: String, lang: String? = null)

    /**
     * Requests that the entry at 1-based [index] be removed from [id]'s queue.
     */
    fun queueRemove(id: DisplayId, index: Int)

    /**
     * Requests that [id] skip to the next queued video now.
     */
    fun queueSkip(id: DisplayId)

    /**
     * Requests that [id]'s queue be emptied.
     */
    fun queueClear(id: DisplayId)

    /**
     * Requests that [id] leave its Sync Group (both displays become unlinked).
     */
    fun unlink(id: DisplayId)

    /**
     * Deletes [id] entirely: purges its persisted data and unregisters it
     * (owner / admin).
     */
    fun delete(id: DisplayId)

    /**
     * Reports [id] for moderation review.
     */
    fun report(id: DisplayId)

    /**
     * Subscribes [listener] to display lifecycle events; close the
     * returned handle to unsubscribe.
     */
    fun on(listener: (DisplayEvent) -> Unit): AutoCloseable
}
