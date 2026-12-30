package com.dreamdisplays.core.server.meta

import kotlinx.coroutines.*

/**
 * Server-side coroutine scope for pure off-thread IO.
 */
object ServerCoroutines {
    @Volatile
    var io: CoroutineScope = newScope(); private set

    /**
     * Makes [io] usable again after a [shutdown]. In singleplayer this object outlives the world, and a cancelled
     * scope ignores everything launched on it.
     *
     * Called on server start.
     */
    fun start() {
        if (!io.isActive) io = newScope()
    }

    /**
     * Cancels all background server IO coroutines.
     *
     * Called on server stop / plugin disable.
     */
    fun shutdown() {
        io.cancel()
    }

    /**
     * Runs everything [shutdown] will.
     */
    fun warmUp() {
        CoroutineScope(SupervisorJob()).cancel()
    }

    private fun newScope() = CoroutineScope(SupervisorJob() + Dispatchers.IO + CoroutineName("Server-IO"))
}
