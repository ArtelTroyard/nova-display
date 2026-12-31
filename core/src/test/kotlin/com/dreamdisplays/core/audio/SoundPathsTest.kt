// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
@file:OptIn(Experimental::class)

package com.dreamdisplays.core.audio

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.media.audio.AcousticMaterial
import com.dreamdisplays.api.media.audio.ListenerPose
import com.dreamdisplays.api.media.audio.SourcePlane
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private typealias Blocks = (x: Int, y: Int, z: Int) -> AcousticMaterial?

/** Sound through a small world of full blocks, with the ground at y = 0 and the display standing on it. */
class SoundPathsTest {
    private val tuning = AcousticProbeTuning(24, 24.0, 6, 0.15, 5, 0.35, 3f, 1.5f, 2, 40, 16.0, 48.0)
    private val paths = SoundPaths(tuning)
    private val stone = AcousticMaterial(1.5f, 1f)
    private val wood = AcousticMaterial(0.4f, 1f)
    private val air: Blocks = { _, _, _ -> null }
    private val ground: Blocks = { _, y, _ -> stone.takeIf { y < 0 } }

    // North-facing displays with their front at z = 10
    private val flat = DisplayBox(0, 0, 10, 3, 2, DisplayFacing.NORTH)
    private val shapes = mapOf(
        "flat" to flat,
        "single block" to DisplayBox(0, 1, 10, 1, 1, DisplayFacing.NORTH),
        "large" to DisplayBox(0, 0, 10, 16, 9, DisplayFacing.NORTH),
        "tall" to DisplayBox(0, 0, 10, 2, 8, DisplayFacing.NORTH),
        "stair-shaped" to DisplayBox(0, 0, 10, 3, 2, DisplayFacing.NORTH, depth = 2),
        "deep" to DisplayBox(0, 0, 10, 3, 5, DisplayFacing.NORTH, depth = 5),
    )

    private operator fun Blocks.plus(other: Blocks): Blocks = { x, y, z -> this(x, y, z) ?: other(x, y, z) }
    private fun DisplayBox.blocks(): Blocks = { x, y, z -> stone.takeIf { contains(x, y, z) } }

    /** Like Minecraft: a ray that starts inside a block meets it 0.1% of the way in. */
    private fun raycast(blocks: Blocks) = SoundRaycast { from, to ->
        val s = doubleArrayOf(from.x, from.y, from.z)
        val d = (to - from).let { doubleArrayOf(it.x, it.y, it.z) }
        val block = IntArray(3) { floor(s[it] + 1e-7 * d[it]).toInt() }
        val next = DoubleArray(3) { if (d[it] == 0.0) Double.MAX_VALUE else (block[it] + (if (d[it] > 0) 1 else 0) - s[it]) / d[it] }
        var t = 0.0
        var hit: SoundHit? = null
        while (hit == null && t <= 1.0) {
            blocks(block[0], block[1], block[2])?.let {
                hit = SoundHit(from + (to - from) * maxOf(t, 0.001), block[0], block[1], block[2], it)
            }
            val axis = next.indices.minBy { next[it] }
            t = next[axis]
            block[axis] += if (d[axis] > 0) 1 else -1
            next[axis] += abs(1 / d[axis])
        }
        hit
    }

    private fun source(box: DisplayBox, x: Double, y: Double, z: Double): ProbeSource {
        val p = box.pose()
        val plane = SourcePlane(
            p.centerX, p.centerY, p.centerZ, p.normalX, p.normalY, p.normalZ, p.uAxisX, p.uAxisY, p.uAxisZ,
            p.vAxisX, p.vAxisY, p.vAxisZ, box.width.toDouble(), box.height.toDouble(),
        )
        return ProbeSource(plane, ListenerPose(x, y, z, 0.0, 0.0, 1.0, 0.0, 1.0, 0.0), box.depth.toDouble())
    }

    /** A player [distance] blocks from the middle of the front, [degrees] to the side. */
    private fun fromSide(box: DisplayBox, degrees: Int, distance: Double): ProbeSource {
        val a = Math.toRadians(degrees.toDouble())
        return source(box, box.centerX + distance * sin(a), 1.62, box.minZ - distance * cos(a))
    }

    private fun occlusion(source: ProbeSource, blocks: Blocks) = paths.occlusion(source, raycast(blocks))
    private fun echo(box: DisplayBox, blocks: Blocks) = paths.reverb(source(box, 0.0, 0.0, 0.0), raycast(box.blocks() + blocks))

    private fun room(half: Int, height: Int, material: AcousticMaterial): Blocks = { x, y, z ->
        material.takeIf { abs(x - 1) > half || y < 0 || y >= height || z > 10 || z < 10 - 2 * half }
    }

    @Test
    fun `no display muffles itself from any angle in front of it`() {
        for ((name, box) in shapes) for (degrees in -85..85 step 5) for (distance in listOf(6.0, 12.0, 40.0)) {
            val source = fromSide(box, degrees, distance)
            assertEquals(0f, occlusion(source, box.blocks() + ground), "$name at $degrees degrees, $distance blocks")
        }
    }

    @Test
    fun `a display set into a wall isn't muffled by the wall around it`() {
        for ((name, box) in shapes) for (degrees in -85..85 step 5) {
            val wall: Blocks = { _, _, z -> stone.takeIf { z >= 10 } }
            assertEquals(0f, occlusion(fromSide(box, degrees, 12.0), wall + ground), "$name at $degrees degrees")
        }
    }

    @Test
    fun `floor and ceiling displays don't muffle themselves`() {
        val floor = DisplayBox(0, -1, 0, 4, 4, DisplayFacing.UP)
        val ceiling = DisplayBox(0, 5, 0, 4, 4, DisplayFacing.DOWN)
        val room: Blocks = { _, y, _ -> stone.takeIf { y < 0 || y >= 5 } }
        for (box in listOf(floor, ceiling)) for (z in listOf(2.0, -2.0, -6.0, -12.0)) {
            assertEquals(0f, occlusion(source(box, 2.0, 1.62, z), room), "${box.facing} from z = $z")
        }
    }

    @Test
    fun `the block between two linked displays belongs to their screen`() {
        val left = source(DisplayBox(4, 0, 10, 3, 2, DisplayFacing.NORTH), 0.0, 0.0, 0.0).plane
        val joined = joinedPlane(source(flat, 0.0, 0.0, 0.0).plane, left)!!
        val row = DisplayBox(0, 0, 10, 7, 2, DisplayFacing.NORTH)
        for (degrees in -85..85 step 5) {
            val source = fromSide(row, degrees, 8.0).copy(plane = joined)
            assertEquals(0f, occlusion(source, row.blocks() + ground), "$degrees degrees")
        }
    }

    @Test
    fun `real walls muffle as before`() {
        val ear = source(flat, 1.5, 1.62, 4.0)
        fun behind(wall: Blocks) = occlusion(ear, flat.blocks() + wall + ground)
        assertEquals(1f, behind { _, _, z -> stone.takeIf { z == 7 } }, "one block")
        assertEquals(1f, behind { _, _, z -> stone.takeIf { z in 6..8 } }, "three blocks")
        assertEquals(0.4f, behind { x, y, z -> stone.takeIf { z == 7 && !(x == 1 && y < 2) } }, 0.01f, "doorway")
        assertEquals(0.2f, behind { x, _, z -> stone.takeIf { z == 7 && x > 1 } }, 0.01f, "half covered")
        assertEquals(1f, occlusion(fromSide(flat, 45, 7.0), flat.blocks() + { _, _, z -> stone.takeIf { z == 7 } }), "from the side")
    }

    @Test
    fun `behind a display only what is behind it muffles`() {
        for ((name, box) in shapes) {
            val behind = source(box, box.centerX, 1.62, box.maxZ + 5.0)
            assertEquals(0f, occlusion(behind, box.blocks() + ground), "$name standing free")
            assertEquals(1f, occlusion(behind, box.blocks() + { _, _, z -> stone.takeIf { z == box.maxZ + 1 } }), "$name on a wall")
        }
    }

    @Test
    fun `a speaker set into a wall isn't muffled by the wall around it`() {
        val speaker = DisplayBox(5, 0, 10, 1, 2, DisplayFacing.NORTH)
        val box = SoundBox(SoundVector(5.0, 0.0, 10.0), SoundVector(6.0, 2.0, 11.0))
        val wall: Blocks = { _, _, z -> stone.takeIf { z >= 10 } }
        for (degrees in -85..85 step 5) {
            val at = fromSide(speaker, degrees, 5.0).listener
            val ear = SoundVector(at.x, at.y, at.z)
            assertEquals(0f, paths.occlusion(box, ear, raycast(speaker.blocks() + ground)), "free at $degrees degrees")
            assertEquals(0f, paths.occlusion(box, ear, raycast(wall + ground)), "in a wall at $degrees degrees")
            val cover: Blocks = { _, _, z -> stone.takeIf { z == 9 } }
            assertEquals(1f, paths.occlusion(box, SoundVector(at.x, at.y, 5.0), raycast(wall + cover + ground)), "covered at $degrees")
        }
        assertEquals(0f, paths.occlusion(box, SoundVector(5.5, 1.0, 10.5), raycast(speaker.blocks())), "from inside")
    }

    @Test
    fun `there is no echo outdoors`() {
        for ((name, box) in shapes) {
            assertEquals(0f, echo(box, air).reverbWetGain, "$name in the sky")
            assertEquals(0f, echo(box, ground).reverbWetGain, "$name on a stone plaza")
            assertEquals(0f, echo(box, { _, _, z -> stone.takeIf { z > box.maxZ } }).reverbWetGain, "$name on a wall outdoors")
        }
    }

    @Test
    fun `echo follows the room`() {
        val small = echo(flat, room(4, 5, stone))
        val hall = echo(flat, room(10, 8, stone))
        val cabin = echo(flat, room(4, 5, wood))
        val yard = echo(flat, { x, y, z -> room(10, 99, stone)(x, y, z).takeIf { y < 8 } })
        assertEquals(0.6f, small.reverbWetGain, 0.01f)
        assertTrue(hall.reverbDecaySeconds > small.reverbDecaySeconds + 0.2f, "a hall echoes longer than a room")
        assertTrue(cabin.reverbWetGain < small.reverbWetGain * 0.6f, "wood echoes less than stone")
        assertTrue(cabin.reverbDamping > 0.5f, "and duller")
        assertTrue(yard.reverbWetGain in 0.05f..0.45f, "a courtyard is in between: ${yard.reverbWetGain}")
        assertEquals(0f, small.occlusion)
    }
}
