package com.dreamdisplays.platform.client.compat.minecraft.client

import net.minecraft.client.Camera
import net.minecraft.client.Minecraft

/**
 * Client state whose accessors moved between versions.
 */
object ClientCompat {
    /**
     * Whether the player is on a server, their own world included. Before 1.20 the game forgets which
     * server it is on when a launcher joins one directly (`--server`), so there the connection counts.
     */
    fun isOnServer(mc: Minecraft): Boolean =
        //? if >=1.20 {
        mc.currentServer != null || mc.isLocalServer
        //?} else
        /*mc.connection != null*/

    /**
     * Game-tick fraction of the current frame.
     */
    fun partialTick(mc: Minecraft): Float {
        //? if >=1.21.11 {
        return mc.deltaTracker.getGameTimeDeltaPartialTick(false)
        //?} else
        /*
        //? if >=1.21.1 {
        return mc.timer.getGameTimeDeltaPartialTick(false)
        //?}
        //? if <1.21.1 {
        return mc.frameTime
        //?}
        */
    }

    /**
     * The render distance option, in chunks.
     */
    fun renderDistanceChunks(mc: Minecraft): Int =
        //? if >=1.19 {
        mc.options.renderDistance().get()
        //?} else
        /*mc.options.renderDistance*/

    /**
     * The game renderer's main camera.
     */
    fun mainCamera(mc: Minecraft): Camera =
        //? if >=26.2 {
        mc.gameRenderer.mainCamera()
        //?} else
        /*mc.gameRenderer.getMainCamera()*/
}
