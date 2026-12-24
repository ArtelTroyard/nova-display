package com.dreamdisplays.core.display

import com.dreamdisplays.api.display.event.DisplayEvent
import com.dreamdisplays.api.display.model.DisplayInfo
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.settings.DisplaySettings
import com.dreamdisplays.api.playback.model.DisplayAccess

/**
 * Default core implementation of [DisplayService].
 */
class DefaultDisplayService(
    private val lookup: DisplayLookup,
    private val mutations: DisplayMutationPort,
) : DisplayService {
    override fun getDisplay(id: DisplayId): DisplayInfo? = lookup.getDisplay(id)
    override fun listDisplays(): List<DisplayInfo> = lookup.listDisplays()
    override fun updateSettings(id: DisplayId, settings: DisplaySettings) = mutations.updateSettings(id, settings)
    override fun setUrl(id: DisplayId, url: String?, lang: String?) = mutations.setUrl(id, url, lang)
    override fun setAccess(id: DisplayId, access: DisplayAccess) = mutations.setAccess(id, access)
    override fun setLoop(id: DisplayId, loop: Boolean) = mutations.setLoop(id, loop)
    override fun setPowered(id: DisplayId, powered: Boolean) = mutations.setPowered(id, powered)
    override fun setAudioRange(id: DisplayId, range: Int?) = mutations.setAudioRange(id, range)
    override fun queueAdd(id: DisplayId, url: String, lang: String?) = mutations.queueAdd(id, url, lang)
    override fun queueRemove(id: DisplayId, index: Int) = mutations.queueRemove(id, index)
    override fun queueSkip(id: DisplayId) = mutations.queueSkip(id)
    override fun queueClear(id: DisplayId) = mutations.queueClear(id)
    override fun unlink(id: DisplayId) = mutations.unlink(id)
    override fun delete(id: DisplayId) = mutations.delete(id)
    override fun report(id: DisplayId) = mutations.report(id)
    override fun on(listener: (DisplayEvent) -> Unit): AutoCloseable = lookup.onDisplayEvent(listener)
}
