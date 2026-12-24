package com.dreamdisplays.core.display

import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.settings.DisplaySettings

/**
 * Display mutation port.
 */
interface DisplayMutationPort {
    /**
     * Updates the display settings for [id].
     */
    fun updateSettings(id: DisplayId, settings: DisplaySettings)

    /**
     * Sets the URL for [id].
     */
    fun setUrl(id: DisplayId, url: String?, lang: String? = null)

    /**
     * Sets who may use [id].
     */
    fun setAccess(id: DisplayId, access: DisplayAccess)

    /**
     * Sets whether [id] replays its video from the start instead of stopping at the end.
     */
    fun setLoop(id: DisplayId, loop: Boolean)

    /**
     * Turns [id] on or off without losing its playback position.
     */
    fun setPowered(id: DisplayId, powered: Boolean)

    /**
     * Sets the max distance in blocks [id]'s audio can be heard at, or `null` for each viewer's default.
     */
    fun setAudioRange(id: DisplayId, range: Int?)

    /**
     * Appends [url] / [lang] to [id]'s queue instead of playing it now.
     */
    fun queueAdd(id: DisplayId, url: String, lang: String? = null)

    /**
     * Removes the entry at 1-based [index] from [id]'s queue.
     */
    fun queueRemove(id: DisplayId, index: Int)

    /**
     * Skips [id] to the next queued video now.
     */
    fun queueSkip(id: DisplayId)

    /**
     * Empties [id]'s queue.
     */
    fun queueClear(id: DisplayId)

    /**
     * Removes [id] from its Sync Group.
     */
    fun unlink(id: DisplayId)

    /**
     * Deletes [id].
     */
    fun delete(id: DisplayId)

    /**
     * Reports [id].
     */
    fun report(id: DisplayId)
}
