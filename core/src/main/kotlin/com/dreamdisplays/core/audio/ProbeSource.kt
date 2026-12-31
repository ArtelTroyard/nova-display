@file:OptIn(Experimental::class)

package com.dreamdisplays.core.audio

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.ListenerPose
import com.dreamdisplays.api.media.audio.SourcePlane

/**
 * Probe geometry for one display: its plane, the listener pose the trace starts from, and how many blocks
 * [depth] the display takes up behind its front.
 */
data class ProbeSource(val plane: SourcePlane, val listener: ListenerPose, val depth: Double = 1.0)
