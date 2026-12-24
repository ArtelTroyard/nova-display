package com.dreamdisplays.platform.client.render

object Exp {
    private val steps = System.getenv("STEPS").orEmpty()
    val rgba = "EXP1" in steps
    val noDraw = "EXP2" in steps
    val solid = "EXP6" in steps
    private val seen = HashSet<String>()

    val fixed = "EXP5" in steps

    /** Leaves blending on like another mod's HUD would: through Minecraft's cache, buffer 0 or 1 only. */
    fun dirty() {
        if ("EXP3" !in steps && "EXP4" !in steps) return
        val m = Class.forName("com.mojang.renderpearl.backend.opengl.GlStateManager").getMethod("_enableBlend", Int::class.javaPrimitiveType)
        if ("EXP3" in steps) m.invoke(null, 0)
        if ("EXP4" in steps) m.invoke(null, 1)
    }

    private var logged = 0

    private fun units(): List<String> {
        val gl = org.lwjgl.opengl.GL11.glGetInteger(0x84E0)
        val out = (0 until 32).map {
            org.lwjgl.opengl.GL13.glActiveTexture(0x84C0 + it)
            "${org.lwjgl.opengl.GL11.glGetInteger(0x8069)}/${org.lwjgl.opengl.GL11.glGetInteger(0x8919)}"
        }
        org.lwjgl.opengl.GL13.glActiveTexture(gl)
        return out + "active=${gl - 0x84C0}"
    }

    private fun cached(): List<String> = runCatching {
        val c = Class.forName("com.mojang.renderpearl.backend.opengl.GlStateManager")
        val t = c.getDeclaredField("TEXTURES").apply { isAccessible = true }.get(null) as Array<*>
        t.map { e -> e!!.javaClass.getDeclaredField("binding").apply { isAccessible = true }.get(e).toString() } +
            "active=${c.getDeclaredField("activeTexture").apply { isAccessible = true }.get(null)}"
    }.getOrElse { listOf("cache: $it") }

    /** Logs which texture units [block] changed, and where Minecraft's cache disagrees with GL. */
    fun <T> watch(block: () -> T): T {
        if (logged > 40) return block()
        val before = units()
        val r = block()
        val after = units()
        if (before != after || logged < 2) {
            logged++
            val cache = cached()
            val diff = after.indices.filter { before[it] != after[it] }.joinToString { "$it:${before[it]}->${after[it]}" }
            val stale = cache.indices.filter { it < 32 && cache[it] != after[it].substringBefore('/') }.joinToString { "$it:cache ${cache[it]} gl ${after[it]}" }
            org.slf4j.LoggerFactory.getLogger("probe").warn("PROBE novadisplay units changed [$diff] stale [$stale] gl ${after.last()} cache ${cache.last()}")
        }
        return r
    }

    fun trace(where: String) {
        val stack = Throwable().stackTrace.drop(2).take(34).joinToString(" < ") { "${it.className.substringAfterLast('.')}.${it.methodName}" }
        if (seen.add(where + stack)) org.slf4j.LoggerFactory.getLogger("probe").warn(
            "PROBE novadisplay $where fbo=${org.lwjgl.opengl.GL11.glGetInteger(0x8CA6)} $stack")
    }
}
