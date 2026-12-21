/* Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.modules.home

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.spotube.plugin_interfaces.plugin_apis.metadata.track.MetadataTrack
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.core.audioplayer.trackKey
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MyWaveTest {
    private fun song(id: String) = QueueEntry.StreamingTrack(
        MetadataTrack(id, id, 150000L, null, null, emptyList(), null, null, null, null, null, null), "")

    private fun local(id: Int) = QueueEntry.LocalTrack("local$id", emptyList(), 150000L, null, url = "/local/$id")

    @Test
    fun onlineFavoritesCanStartRecommendationsWithoutLosingLocalTracks() = runTest {
        val locals = (1..25).map(::local)
        val saved = (1..25).map { song("saved$it") }
        val seeds = supplementWaveSeeds(locals) { saved }
        assertEquals(25, seeds.size)
        assertEquals(locals.first(), seeds.first())
        assertTrue(seeds.any { it is QueueEntry.StreamingTrack })
        assertEquals(saved, supplementWaveSeeds(emptyList()) { saved })
    }

    @Test
    fun unavailableFavoritesLeaveTheLocalWavePlayable() = runTest {
        val locals = listOf(local(1))
        assertEquals(locals, supplementWaveSeeds(locals) { emptyList() })
        assertEquals(locals, supplementWaveSeeds(locals) { error("Offline") })
        assertEquals(locals, supplementWaveSeeds(locals) { awaitCancellation() })
        val online = listOf(song("heard"))
        assertEquals(online, supplementWaveSeeds(online) { error("Not needed") })
    }

    @Test
    fun historyWeightsRepeatsAndExcludesBlockedTracks() {
        val history = listOf("a", "b", "a", "blocked").map(::song)
        val seeds = waveSeeds(history, listOf(song("c"), song("a")), setOf("blocked"), emptySet(), Random(1))
        assertEquals(listOf("a", "b", "c"), seeds.map { it.trackKey() })
    }

    @Test
    fun discoveriesAreInterleavedWithoutReplayingSeeds() {
        val familiar = listOf("a", "b").map(::song)
        val recommendations = listOf("a", "c", "c", "d", "e").map(::song)
        assertEquals(listOf("c", "a", "d", "b", "e"), waveMix(familiar, recommendations).map { it.trackKey() })
        assertEquals(familiar, waveMix(familiar, emptyList()))
        assertTrue(waveMix(emptyList(), emptyList()).isEmpty())
    }
}
