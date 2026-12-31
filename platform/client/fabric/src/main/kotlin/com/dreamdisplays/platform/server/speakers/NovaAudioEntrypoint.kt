// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.server.speakers

import net.fabricmc.api.ModInitializer
import net.fabricmc.loader.api.FabricLoader

/**
 * Connects to Nova Audio when it is installed.
 */
class NovaAudioEntrypoint : ModInitializer {
    override fun onInitialize() {
        connectNovaAudio(FabricLoader.getInstance().isModLoaded("novaaudio")) { NovaAudioDisplays.connect() }
    }
}
