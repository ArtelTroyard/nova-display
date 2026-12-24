package com.dreamdisplays.platform.client.render

object Exp {
    private val steps = System.getenv("STEPS").orEmpty()
    val rgba = "EXP1" in steps
    val noDraw = "EXP2" in steps
    val solid = "EXP6" in steps
    private val seen = HashSet<String>()

    fun trace(where: String) {
        val stack = Throwable().stackTrace.drop(2).take(34).joinToString(" < ") { "${it.className.substringAfterLast('.')}.${it.methodName}" }
        if (seen.add(where + stack)) org.slf4j.LoggerFactory.getLogger("probe").warn(
            "PROBE novadisplay $where fbo=${org.lwjgl.opengl.GL11.glGetInteger(0x8CA6)} $stack")
    }
}
