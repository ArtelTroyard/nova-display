@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.acoustics

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.AcousticEnvironment
import com.dreamdisplays.core.audio.AcousticProbePort
import com.dreamdisplays.core.audio.AcousticProbeTuning
import com.dreamdisplays.core.audio.ProbeSource
import com.dreamdisplays.core.audio.SoundHit
import com.dreamdisplays.core.audio.SoundPaths
import com.dreamdisplays.core.audio.SoundRaycast
import com.dreamdisplays.core.audio.SoundVector
import com.dreamdisplays.api.media.audio.AcousticMaterial
import com.dreamdisplays.api.media.audio.ListenerPose
import net.minecraft.client.Minecraft
import net.minecraft.tags.BlockTags
import net.minecraft.tags.TagKey
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.block.Block
import com.dreamdisplays.platform.client.compat.minecraft.world.BlockSound
import com.dreamdisplays.platform.client.compat.minecraft.world.BlockSoundCompat
import com.dreamdisplays.platform.client.compat.minecraft.world.BlockSounds
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3

/**
 * Platform-side voxel raytracer: finds the blocks that [SoundPaths] follows the sound through.
 */
class VoxelProbe(private val tuning: AcousticProbeTuning) : AcousticProbePort {
    private val TRANSPARENT_TAGS: Set<TagKey<Block>> = [BlockTags.LEAVES]

    private fun isTransparent(state: BlockState): Boolean = TRANSPARENT_TAGS.any { state.`is`(it) }

    private val paths = SoundPaths(tuning)

    private val MATERIALS: Map<BlockSound, AcousticMaterial> = buildMaterialTable()

    override fun probeOcclusion(source: ProbeSource): Float = runCatching {
        paths.occlusion(source, raycast() ?: return 0f)
    }.getOrDefault(0f)

    override fun probeReverb(source: ProbeSource): AcousticEnvironment = runCatching {
        paths.reverb(source, raycast() ?: return AcousticEnvironment.OPEN_AIR)
    }.getOrDefault(AcousticEnvironment.OPEN_AIR)

    /**
     * Occlusion from 0 (open) to 1 (blocked) between [speaker] and [listener]. The speaker's own blocks don't count.
     */
    fun probeOcclusion(speaker: PlacedSpeaker, listener: ListenerPose): Float = runCatching {
        paths.occlusion(speaker.blocks, SoundVector(listener.x, listener.y, listener.z), raycast() ?: return 0f)
    }.getOrDefault(0f)

    private fun raycast(): SoundRaycast? {
        val mc = Minecraft.getInstance()
        val level = mc.level ?: return null
        val entity = mc.player ?: return null
        return SoundRaycast { from, to ->
            val hit = level.clip(
                ClipContext(
                    Vec3(from.x, from.y, from.z), Vec3(to.x, to.y, to.z),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity,
                )
            )
            if (hit.type != HitResult.Type.BLOCK) return@SoundRaycast null
            val state = level.getBlockState(hit.blockPos)
            SoundHit(
                SoundVector(hit.location.x, hit.location.y, hit.location.z), hit.blockPos.x, hit.blockPos.y, hit.blockPos.z,
                if (isTransparent(state)) null else materialFor(state),
            )
        }
    }

    private fun materialFor(state: BlockState): AcousticMaterial {
        val soundType = BlockSoundCompat.soundOf(state) ?: return AcousticMaterial.DEFAULT
        return MATERIALS[soundType] ?: AcousticMaterial.DEFAULT
    }

    private fun buildMaterialTable(): Map<BlockSound, AcousticMaterial> {
        fun m(reflectivity: Float, occlusion: Float = 1.0f) = AcousticMaterial(reflectivity, occlusion)
        val map = HashMap<BlockSound, AcousticMaterial>()
        fun put(type: BlockSound?, material: AcousticMaterial) {
            if (type != null) map[type] = material
        }

        val stone = m(1.5f)

        put(BlockSounds.STONE, stone); put(BlockSounds.DEEPSLATE, stone); put(BlockSounds.TUFF, stone)
        put(BlockSounds.CALCITE, stone); put(BlockSounds.BASALT, stone)
        put(BlockSoundCompat.AMETHYST, stone)
        put(BlockSounds.BONE_BLOCK, stone); put(BlockSounds.NETHER_BRICKS, stone); put(BlockSounds.NETHERITE_BLOCK, stone)
        put(BlockSounds.METAL, m(1.25f)); put(BlockSounds.COPPER, m(1.25f))
        put(BlockSounds.NETHERRACK, m(1.1f))
        put(BlockSounds.GLASS, m(0.75f, 0.1f))
        put(BlockSounds.WOOD, m(0.4f)); put(BlockSounds.STEM, m(0.4f))
        put(BlockSounds.GRAVEL, m(0.3f)); put(BlockSounds.GRASS, m(0.3f))
        put(BlockSounds.SAND, m(0.2f)); put(BlockSounds.SOUL_SAND, m(0.2f))
        put(BlockSounds.SOUL_SOIL, m(0.2f)); put(BlockSounds.CORAL_BLOCK, m(0.2f))
        put(BlockSounds.SNOW, m(0.15f, 0.1f)); put(BlockSounds.POWDER_SNOW, m(0.15f, 0.1f))
        put(BlockSounds.WOOL, m(0.1f, 1.5f)); put(BlockSounds.HONEY_BLOCK, m(0.1f, 0.5f))
        put(BlockSounds.MOSS, m(0.1f, 0.75f)); put(BlockSounds.WET_GRASS, m(0.2f, 0.1f))

        return map
    }
}
