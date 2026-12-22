package com.dreamdisplays.api.media.player

/**
 * Purges any cached resolution for a media URL so the next resolve hits the network fresh.
 *
 * @since 1.8.x
 */
fun interface CacheInvalidator {
    /**
     * Invalidate cache.
     */
    fun invalidate(url: String)

    /**
     * Like [invalidate], for a [url] whose resolved streams the host cut off partway: the next
     * resolve should also prefer a different source over the one that was cut off.
     */
    fun invalidateCutShort(url: String) = invalidate(url)
}
