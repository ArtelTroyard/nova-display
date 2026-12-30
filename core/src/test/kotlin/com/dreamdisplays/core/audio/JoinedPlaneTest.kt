// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
@file:OptIn(Experimental::class)

package com.dreamdisplays.core.audio

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.media.audio.SourcePlane
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JoinedPlaneTest {
    private fun plane(x: Int, y: Int, z: Int, width: Int, height: Int, facing: DisplayFacing): SourcePlane {
        val pose = DisplayBox(x, y, z, width, height, facing, 1).pose()
        return SourcePlane(
            pose.centerX, pose.centerY, pose.centerZ, pose.normalX, pose.normalY, pose.normalZ,
            pose.uAxisX, pose.uAxisY, pose.uAxisZ, pose.vAxisX, pose.vAxisY, pose.vAxisZ,
            width.toDouble(), height.toDouble(),
        )
    }

    @Test
    fun displaysSideBySideSoundLikeOneWideScreen() {
        for (facing in listOf(DisplayFacing.NORTH, DisplayFacing.SOUTH)) {
            val right = plane(0, -60, 5, 3, 2, facing)
            val both = plane(0, -60, 5, 6, 2, facing)
            val left = plane(3, -60, 5, 3, 2, facing)
            assertEquals(both, joinedPlane(right, left))
            assertEquals(both, joinedPlane(left, right))
        }
    }

    @Test
    fun aBlockBetweenTheDisplaysCounts() {
        val joined = joinedPlane(plane(5, 0, 0, 3, 2, DisplayFacing.EAST), plane(5, 0, 4, 3, 2, DisplayFacing.EAST))
        assertEquals(plane(5, 0, 0, 7, 2, DisplayFacing.EAST), joined)
    }

    @Test
    fun displaysOnTopOfEachOtherSoundLikeOneTallScreen() {
        val joined = joinedPlane(plane(0, 0, 0, 4, 2, DisplayFacing.WEST), plane(0, 2, 0, 4, 2, DisplayFacing.WEST))
        assertEquals(plane(0, 0, 0, 4, 4, DisplayFacing.WEST), joined)
    }

    @Test
    fun otherLayoutsStayTwoScreens() {
        val screen = plane(0, 0, 0, 3, 2, DisplayFacing.NORTH)
        assertNull(joinedPlane(screen, plane(0, 0, 1, 3, 2, DisplayFacing.SOUTH)), "back to back")
        assertNull(joinedPlane(screen, plane(3, 0, 1, 3, 2, DisplayFacing.NORTH)), "one behind the other")
        assertNull(joinedPlane(screen, plane(3, 0, 0, 3, 2, DisplayFacing.EAST)), "around a corner")
    }
}
