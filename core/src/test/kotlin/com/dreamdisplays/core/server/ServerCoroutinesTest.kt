// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server

import com.dreamdisplays.core.server.meta.ServerCoroutines
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class ServerCoroutinesTest {
    @Test
    fun `work runs again in the next singleplayer world`() = runBlocking {
        val runs = AtomicInteger()
        ServerCoroutines.shutdown()
        joinAll(ServerCoroutines.io.launch { runs.incrementAndGet() })
        assertEquals(0, runs.get(), "a stopped scope runs nothing")

        ServerCoroutines.start()
        joinAll(ServerCoroutines.io.launch { runs.incrementAndGet() })
        assertEquals(1, runs.get())
    }

    @Test
    fun `starting twice keeps the running scope`() {
        ServerCoroutines.start()
        val scope = ServerCoroutines.io
        ServerCoroutines.start()
        assertSame(scope, ServerCoroutines.io)
    }
}
