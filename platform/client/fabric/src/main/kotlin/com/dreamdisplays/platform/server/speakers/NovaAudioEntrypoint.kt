// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.server.speakers

import net.fabricmc.api.ModInitializer
import net.fabricmc.loader.api.FabricLoader
import org.slf4j.LoggerFactory

/**
 * Connects to Nova Audio when it is installed. Its API can still change: a version that doesn't fit is
 * reported in the log, and Nova Display runs without it.
 */
class NovaAudioEntrypoint : ModInitializer {
    override fun onInitialize() {
        if (!FabricLoader.getInstance().isModLoaded("novaaudio")) return
        try {
            NovaAudioDisplays.connect()
        } catch (e: LinkageError) {
            LoggerFactory.getLogger(javaClass)
                .error("This version of Nova Audio doesn't work with this Nova Display. Update both mods.", e)
        }
    }
}
