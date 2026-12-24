package com.dreamdisplays.platform.client.display.playback

import com.dreamdisplays.core.playback.SharedPlayback
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import org.slf4j.LoggerFactory

/**
 * Runs two linked displays on one player (#77): one of them owns it, the other shows its picture.
 * The rules are in [SharedPlayback]; everything else keeps a player per display.
 *
 * This is the client's own business. The server still sends each display its own state, and the
 * displays stay two displays for commands, permissions and the menu.
 *
 * Client thread only.
 */
internal object LinkedPlayback {
    private val logger = LoggerFactory.getLogger(javaClass)

    /**
     * How long a pair that no longer matches keeps its shared player. Changing the video, power or
     * mode of a pair arrives as one packet per display, and in between the two look different.
     */
    private const val SPLIT_GRACE_TICKS = 10

    /**
     * Called before [screen] creates a player for [url]: shows the linked display's player instead when
     * that is possible, and returns `true` if so.
     */
    fun join(screen: DisplayScreen, url: String, lang: String): Boolean {
        if (screen.sharedFrom == null) {
            val owner = ownerFor(side(screen, url)) ?: return false
            screen.media.shutdown()?.stop()
            screen.onVideoSwapped(url, lang)
            share(screen, owner)
        } else {
            // Still sharing: the owner's own packet brings it to the same video, else tick() splits them
            screen.onVideoSwapped(url, lang)
            reportDuration(screen)
        }
        return true
    }

    /**
     * The loaded display whose player [candidate] could show, or `null` when it needs its own.
     */
    fun ownerFor(candidate: SharedPlayback.Side): DisplayScreen? {
        val owner = candidate.linkedTo?.let { LiveDisplays.current.screens[it] } ?: return null
        return owner.takeIf { ownsPlayer(it) && SharedPlayback.canShare(side(it), candidate) }
    }

    /**
     * Keeps [screen] in the right state: splits a pair that stopped matching, starts the player of a
     * display left without one, and joins two players once a pair matches.
     */
    fun tick(screen: DisplayScreen) {
        val owner = screen.sharedFrom
        if (owner != null) {
            if (SharedPlayback.canShare(side(owner), side(screen))) screen.unmatchedTicks = 0
            else if (++screen.unmatchedTicks >= SPLIT_GRACE_TICKS) {
                split(screen)
                screen.startOwnPlayer()
            }
            return
        }
        if (screen.needsOwnPlayer) {
            screen.needsOwnPlayer = false
            screen.startOwnPlayer()
            return
        }
        if (!ownsPlayer(screen) || screen.errored) return
        val partner = ownerFor(side(screen)) ?: return
        if (partner.errored) return
        if (!SharedPlayback.firstOwns(partner.uuid, partner.isVideoStarted, screen.uuid, screen.isVideoStarted)) return
        screen.media.shutdown()?.stop()
        share(screen, partner)
    }

    /**
     * Ends sharing for [screen]. Returns `true` if it showed another display's player: it then has none
     * and the caller must start one.
     */
    fun split(screen: DisplayScreen): Boolean {
        val owner = screen.endSharing(holdPicture = true) ?: return false
        logger.info("Display {} no longer shares the player of {}.", screen.uuid, owner.uuid)
        return true
    }

    /**
     * [screen] was turned off: if it shows another display's player, it stops doing so at once.
     */
    fun leave(screen: DisplayScreen) {
        screen.endSharing(holdPicture = false)
    }

    /**
     * [screen] is going away. A display that shows its player gets its own on the next tick, unless it
     * goes away too.
     */
    fun release(screen: DisplayScreen) {
        screen.endSharing(holdPicture = false)
        val partner = screen.sharedTo ?: return
        partner.endSharing(holdPicture = false)
        partner.needsOwnPlayer = true
    }

    private fun share(screen: DisplayScreen, owner: DisplayScreen) {
        screen.unmatchedTicks = 0
        screen.needsOwnPlayer = false
        screen.shareFrom(owner)
        reportDuration(screen)
        logger.info("Display {} shares the player of {}.", screen.uuid, owner.uuid)
    }

    private fun reportDuration(screen: DisplayScreen) {
        val owner = screen.sharedFrom ?: return
        owner.media.whenInitialized {
            if (screen.sharedFrom === owner && screen.videoUrl == owner.videoUrl) screen.media.reportDurationIfNeeded()
        }
    }

    private fun ownsPlayer(screen: DisplayScreen): Boolean = screen.sharedFrom == null && screen.media.player != null

    private fun side(screen: DisplayScreen, url: String = screen.videoUrl.orEmpty()) = SharedPlayback.Side(
        id = screen.uuid,
        linkedTo = screen.linkedTo,
        url = url,
        mode = screen.mode,
        width = screen.width,
        height = screen.height,
        qualityCap = screen.qualityCap,
        powered = screen.powered,
        inWatchParty = screen.watchParty != null,
        virtual = screen.virtual,
    )
}
