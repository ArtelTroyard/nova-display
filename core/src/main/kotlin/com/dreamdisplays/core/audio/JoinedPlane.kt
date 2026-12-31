// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
@file:OptIn(Experimental::class)

package com.dreamdisplays.core.audio

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.SourcePlane
import kotlin.math.abs

/** How parallel two screens must be, as the cosine of the angle between them. */
private const val PARALLEL_COSINE = 0.999

/** How far one screen may stand in front of the other, in blocks. */
private const val MAX_OFFSET_BLOCKS = 0.1

/**
 * One screen that covers [a] and [b], for two linked displays that share their sound (#77): next to each
 * other or on top of each other, facing the same way. The left channel then comes from the left display and
 * the right one from the right display. `null` when they don't form one flat screen, such as back to back.
 */
fun joinedPlane(a: SourcePlane, b: SourcePlane): SourcePlane? {
    if (a.normalX * b.normalX + a.normalY * b.normalY + a.normalZ * b.normalZ < PARALLEL_COSINE) return null
    if (a.uAxisX * b.uAxisX + a.uAxisY * b.uAxisY + a.uAxisZ * b.uAxisZ < PARALLEL_COSINE) return null
    val dx = b.centerX - a.centerX
    val dy = b.centerY - a.centerY
    val dz = b.centerZ - a.centerZ
    if (abs(dx * a.normalX + dy * a.normalY + dz * a.normalZ) > MAX_OFFSET_BLOCKS) return null

    // Both rectangles measured from the middle of a, along its two sides
    val du = dx * a.uAxisX + dy * a.uAxisY + dz * a.uAxisZ
    val dv = dx * a.vAxisX + dy * a.vAxisY + dz * a.vAxisZ
    val minU = minOf(-a.width / 2, du - b.width / 2)
    val maxU = maxOf(a.width / 2, du + b.width / 2)
    val minV = minOf(-a.height / 2, dv - b.height / 2)
    val maxV = maxOf(a.height / 2, dv + b.height / 2)
    val u = (minU + maxU) / 2
    val v = (minV + maxV) / 2
    return a.copy(
        centerX = a.centerX + a.uAxisX * u + a.vAxisX * v,
        centerY = a.centerY + a.uAxisY * u + a.vAxisY * v,
        centerZ = a.centerZ + a.uAxisZ * u + a.vAxisZ * v,
        width = maxU - minU,
        height = maxV - minV,
    )
}
