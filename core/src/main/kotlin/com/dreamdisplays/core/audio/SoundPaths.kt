@file:OptIn(Experimental::class)

package com.dreamdisplays.core.audio

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.AcousticEnvironment
import com.dreamdisplays.api.media.audio.AcousticMaterial
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A point in the world, or a direction.
 */
data class SoundVector(val x: Double, val y: Double, val z: Double) {
    operator fun plus(o: SoundVector): SoundVector = SoundVector(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: SoundVector): SoundVector = SoundVector(x - o.x, y - o.y, z - o.z)
    operator fun times(k: Double): SoundVector = SoundVector(x * k, y * k, z * k)
    fun dot(o: SoundVector): Double = x * o.x + y * o.y + z * o.z
    fun distanceTo(o: SoundVector): Double = (this - o).let { sqrt(it.dot(it)) }
}

/**
 * The first block a ray meets: where, which block, and what it is made of. [material] is `null` for a block
 * that sound passes through, such as leaves.
 */
class SoundHit(val at: SoundVector, val blockX: Int, val blockY: Int, val blockZ: Int, val material: AcousticMaterial?)

/**
 * Finds the first block with a collision shape between two points, or `null` when the way is free.
 * A ray that starts inside a block meets that block at its start.
 */
fun interface SoundRaycast {
    fun cast(from: SoundVector, to: SoundVector): SoundHit?
}

/** How far in front of a screen or speaker its sound starts, in blocks, so its own blocks are never in the way. */
private const val FRONT_GAP = 0.05

/**
 * Follows sound through the blocks around a display. Knows nothing about Minecraft, so it can be tested.
 */
class SoundPaths(private val tuning: AcousticProbeTuning) {
    private val rayDirections: List<SoundVector> = run {
        val golden = PI * (3.0 - sqrt(5.0)) // = 2.399963... rad
        List(tuning.reverbRays) { i ->
            val y = 1.0 - (i + 0.5) / tuning.reverbRays * 2.0
            val r = sqrt((1.0 - y * y).coerceAtLeast(0.0))
            val theta = golden * i
            SoundVector(cos(theta) * r, y, sin(theta) * r)
        }
    }

    /**
     * Occlusion from 0 (open) to 1 (blocked) between the screen of [source] and its listener.
     */
    fun occlusion(source: ProbeSource, world: SoundRaycast): Float {
        val plane = source.plane
        val ear = SoundVector(source.listener.x, source.listener.y, source.listener.z)
        // Aimed at the front, not the middle of the blocks: from the side, a ray to the middle of a screen that is
        // set into a wall goes through the wall next to it.
        val center = frontOf(source)
        val u = SoundVector(plane.uAxisX, plane.uAxisY, plane.uAxisZ) * (plane.width * tuning.occlusionSampleInset)
        val v = SoundVector(plane.vAxisX, plane.vAxisY, plane.vAxisZ) * (plane.height * tuning.occlusionSampleInset)
        val targets = listOf(center, center + u, center - u, center + v, center - v)
        var sum = 0f
        val own = screenBox(source)
        for (target in targets) sum += occlusionAlong(world, ear, target, own)
        return (sum / targets.size / tuning.maxOcclusion).coerceIn(0f, 1f)
    }

    /**
     * Occlusion from 0 (open) to 1 (blocked) between a speaker made of [blocks] and [ear].
     */
    fun occlusion(blocks: SoundBox, ear: SoundVector, world: SoundRaycast): Float =
        (occlusionAlong(world, ear, blocks.nearestTo(ear, FRONT_GAP), blocks) / tuning.maxOcclusion).coerceIn(0f, 1f)

    /** The way from [ear] to [target]. The blocks in [own] don't count: from behind, sound passes through them. */
    private fun occlusionAlong(world: SoundRaycast, ear: SoundVector, target: SoundVector, own: SoundBox): Float {
        var start = ear
        var accum = 0f
        var steps = 0
        var passedOwn = false
        while (steps < tuning.maxOcclusionSteps) {
            val hit = world.cast(start, target) ?: break // Reached the screen unobstructed from here
            if (own.contains(hit)) {
                if (passedOwn) break // Only a rounding error can lead back into a box
                passedOwn = true
                start = own.exit(hit.at, target) ?: break
                continue
            }
            steps++
            if (hit.material != null) {
                accum += hit.material.occlusion
                if (accum >= tuning.maxOcclusion) return tuning.maxOcclusion
            }
            val dir = (target - start) * (1.0 / target.distanceTo(start))
            start = hit.at + dir * tuning.occlusionStepEpsilon // Step just past this wall and look for the next
        }
        return accum
    }

    private fun frontOf(source: ProbeSource): SoundVector {
        val plane = source.plane
        val normal = SoundVector(plane.normalX, plane.normalY, plane.normalZ)
        return SoundVector(plane.centerX, plane.centerY, plane.centerZ) + normal * (source.depth / 2 + FRONT_GAP)
    }

    private fun screenBox(source: ProbeSource): SoundBox {
        val p = source.plane
        val half = SoundVector(
            (abs(p.uAxisX) * p.width + abs(p.vAxisX) * p.height + abs(p.normalX) * source.depth) / 2,
            (abs(p.uAxisY) * p.width + abs(p.vAxisY) * p.height + abs(p.normalY) * source.depth) / 2,
            (abs(p.uAxisZ) * p.width + abs(p.vAxisZ) * p.height + abs(p.normalZ) * source.depth) / 2,
        )
        val center = SoundVector(p.centerX, p.centerY, p.centerZ)
        return SoundBox(center - half, center + half)
    }

    /**
     * Echo of the space that the screen of [source] faces; its occlusion is 0. Ground alone doesn't echo: how
     * enclosed the space is comes from the rays that don't point down. Only a screen that faces straight down
     * has none of those, and counts them all.
     */
    fun reverb(source: ProbeSource, world: SoundRaycast): AcousticEnvironment {
        val origin = frontOf(source)
        val normal = SoundVector(source.plane.normalX, source.plane.normalY, source.plane.normalZ)
        // Rays towards the back are turned to the front, where the listeners are.
        val directions = rayDirections.map { dir -> dir.dot(normal).let { if (it < 0) dir - normal * (2 * it) else dir } }
        val level = directions.count { it.y >= 0 }
        var hits = 0
        var levelHits = 0
        var pathSum = 0.0
        var reflSum = 0.0
        for (dir in directions) {
            val result = castReverbRay(world, origin, dir)
            if (result != null) {
                hits++
                if (dir.y >= 0) levelHits++
                pathSum += result.first
                reflSum += result.second
            }
        }
        val enclosure = if (level > 0) levelHits.toFloat() / level else hits.toFloat() / directions.size
        if (enclosure == 0f) return AcousticEnvironment.OPEN_AIR

        val meanFreePath = (pathSum / hits).toFloat()
        val reflNorm = (reflSum / hits / tuning.maxReflectivity).toFloat().coerceIn(0f, 1f)
        val size = (meanFreePath / tuning.reverbMaxDistance.toFloat()).coerceIn(0f, 1f)

        val decay = ((0.25f + 2.5f * size) * (0.35f + 0.65f * reflNorm))
        val wet = (enclosure * (0.3f + 0.7f * reflNorm) * 0.6f).coerceIn(0f, 1f)
        val damping = 1f - reflNorm
        return AcousticEnvironment(0f, decay, wet, damping)
    }

    private fun castReverbRay(world: SoundRaycast, origin: SoundVector, dir: SoundVector): Pair<Double, Float>? {
        var start = origin
        var traveled = 0.0
        for (step in 0 until tuning.reverbMaxPierceSteps) {
            val remaining = tuning.reverbMaxDistance - traveled
            if (remaining <= 0.0) return null
            val hit = world.cast(start, start + dir * remaining) ?: return null
            val segment = hit.at.distanceTo(start)
            if (hit.material == null) {
                traveled += segment + tuning.occlusionStepEpsilon
                start = hit.at + dir * tuning.occlusionStepEpsilon
                continue
            }
            return (traveled + segment) to hit.material.reflectivity
        }
        return null
    }
}

/**
 * The blocks a screen or speaker is made of, as one box from [min] to [max].
 */
class SoundBox(val min: SoundVector, val max: SoundVector) {
    fun contains(hit: SoundHit): Boolean =
        hit.blockX + 0.5 in min.x..max.x && hit.blockY + 0.5 in min.y..max.y && hit.blockZ + 0.5 in min.z..max.z

    /** The point closest to [p] on this box grown by [gap], or [p] itself when it is inside. */
    fun nearestTo(p: SoundVector, gap: Double): SoundVector = SoundVector(
        p.x.coerceIn(min.x - gap, max.x + gap), p.y.coerceIn(min.y - gap, max.y + gap), p.z.coerceIn(min.z - gap, max.z + gap),
    )

    /** Where the way from [from], inside this box, to [target] leaves it, or `null` when [target] is inside too. */
    fun exit(from: SoundVector, target: SoundVector): SoundVector? {
        val way = target - from
        fun part(at: Double, along: Double, low: Double, high: Double): Double = when {
            along > 0 -> (high - at) / along
            along < 0 -> (low - at) / along
            else -> Double.MAX_VALUE
        }
        val out = minOf(part(from.x, way.x, min.x, max.x), part(from.y, way.y, min.y, max.y), part(from.z, way.z, min.z, max.z))
        return if (out >= 1.0) null else from + way * (out.coerceAtLeast(0.0) + EXIT_STEP / target.distanceTo(from))
    }

    private companion object {
        /** A little past the box, in blocks, so that rounding can't find its last block again. */
        const val EXIT_STEP = 1e-4
    }
}
