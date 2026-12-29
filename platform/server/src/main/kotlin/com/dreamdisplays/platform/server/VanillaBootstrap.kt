package com.dreamdisplays.platform.server

import com.dreamdisplays.platform.server.storage.ServerStores
import com.dreamdisplays.core.server.managers.ChangeLockout
import com.dreamdisplays.platform.server.managers.DisplayManager
import com.dreamdisplays.platform.server.managers.StorageManager
import com.dreamdisplays.platform.server.managers.VanillaSelectionVisualizer
import com.dreamdisplays.core.server.meta.ServerCoroutines
import com.dreamdisplays.core.server.meta.Updater
import com.dreamdisplays.platform.server.playback.*
import com.dreamdisplays.platform.server.proxy.VanillaProxyBridge
import com.dreamdisplays.platform.server.api.VanillaServerApi
import com.dreamdisplays.core.server.storage.StorageBackend
import com.dreamdisplays.platform.server.utils.net.VanillaDisplayActions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.minecraft.server.MinecraftServer
import java.io.File
import kotlin.time.Duration.Companion.milliseconds

/**
 * Shared `Fabric` / `NeoForge` server-lifecycle bootstrap: storage bring-up, display registration, playback transport
 * wiring,
 * and the repeating background tasks.
 */
@ModLoaderOnly
object VanillaBootstrap {
    /**
     * Connects storage, loads displays, binds playback, and starts the repeating tasks.
     */
    fun onServerStarted(server: MinecraftServer, dataDir: File) {
        // First, so that nothing of the last singleplayer world is left even if the storage below fails to open.
        DisplayManager.clear()
        ServerCoroutines.start()
        val s = VanillaServerState.config.storage
        val storage = StorageManager(
            backend = StorageBackend.fromConfig(s.type), dataDir = dataDir,
            tablePrefix = s.tablePrefix,
            host = s.host, port = s.port, database = s.database,
            username = s.username, password = s.password, useSSL = s.useSSL,
        )
        VanillaServerState.storage = storage
        storage.createSchema()
        DisplayManager.register(storage.loadAllVanillaDisplays())
        VanillaPlaybackTransport.bind(server)
        WatchPartyManager.init(VanillaPlaybackTransport)
        TimelineManager.init(VanillaPlaybackTransport)
        FullscreenBroadcastManager.init(VanillaPlaybackTransport)
        FullscreenBroadcastManager.restore()
        PipPinManager.init(VanillaPlaybackTransport)
        PipPinManager.restore()
        ChangeLockout.init(ServerStores.changeLockout)
        ScheduledPlaybackManager.init(VanillaPlaybackTransport)
        ScheduledPlaybackManager.restoreOnStartup()
        VanillaProxyBridge.init(
            VanillaServerState.config.proxy.enabled,
            VanillaServerState.config.proxy.clock_sync_interval
        )
        startRepeatingTasks(server)
        VanillaServerApi.start()
    }

    /**
     * Persists all displays and disconnects storage.
     */
    fun onServerStopping() {
        VanillaServerApi.stop()
        DisplayManager.save { VanillaServerState.storage?.saveDisplay(it) }
        ServerCoroutines.shutdown()
        VanillaServerState.storage?.disconnect()
    }

    private fun startRepeatingTasks(server: MinecraftServer) {
        val settings = VanillaServerState.config.settings

        ServerCoroutines.io.launch {
            while (!server.isStopped) {
                delay(1000L.milliseconds)
                runCatching {
                    server.execute {
                        DisplayManager.updateAllDisplays(server)
                        server.playerList.players.forEach(VanillaDisplayActions::sendServerHelloIfChanged)
                        TimelineManager.tick()
                        WatchPartyManager.tick()
                        FullscreenBroadcastManager.tick()
                        VanillaProxyBridge.tick(server)
                    }
                }
            }
        }

        if (settings.particlesEnabled) {
            ServerCoroutines.io.launch {
                while (!server.isStopped) {
                    delay((settings.particleRenderDelay * 50L).milliseconds)
                    runCatching { server.execute { VanillaSelectionVisualizer.tick(server) } }
                }
            }
        }

        if (settings.updatesEnabled) {
            ServerCoroutines.io.launch {
                val check = {
                    val includeBetas = VanillaServerState.config.settings.betaUpdates
                    runCatching { Updater.checkForUpdates(settings.repoOwner, settings.repoName, includeBetas) }
                }
                delay(1000L.milliseconds)
                check()
                while (!server.isStopped) {
                    delay((60L * 60L * 1000L).milliseconds)
                    check()
                }
            }
        }
    }
}
