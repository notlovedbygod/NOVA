/* Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */
package org.spotube.spotube.modules.home

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import org.spotube.spotube.core.audioplayer.QueueEntry
import org.spotube.spotube.core.audioplayer.trackKey
import kotlin.random.Random

enum class WaveState { Idle, Loading, Empty, Failed, Guest }

/** Recent repeats give a track more weight, but never give it two positions in the mix. */
internal fun waveSeeds(
    history: List<QueueEntry>,
    library: List<QueueEntry>,
    blockedTracks: Set<String>,
    blockedArtists: Set<String>,
    random: Random = Random.Default
): List<QueueEntry> {
    val recent = history.take(100)
    val frequency = recent.groupingBy { it.trackKey() }.eachCount()
    return (recent + library).asSequence()
        .filter { it.trackKey().isNotBlank() }
        .filter { entry ->
            entry !is QueueEntry.StreamingTrack ||
                (entry.track.id !in blockedTracks && entry.track.artists.none { it.id in blockedArtists })
        }
        .distinctBy { it.trackKey() }
        .toList().shuffled(random)
        .sortedByDescending { frequency[it.trackKey()] ?: 0 }
        .take(25)
}

/** Keep the local mix playable if the optional saved-tracks source is unavailable. */
internal suspend fun supplementWaveSeeds(
    seeds: List<QueueEntry>,
    loadSaved: suspend () -> List<QueueEntry>
): List<QueueEntry> {
    if (seeds.any { it is QueueEntry.StreamingTrack }) return seeds
    val saved = try {
        withTimeoutOrNull(3_000) { loadSaved() } ?: error("Saved tracks timed out")
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (seeds.isEmpty()) throw e
        return seeds
    }
    return waveMix(saved, seeds).take(25)
}

/** Alternate discoveries and familiar tracks, using either source alone if the other runs out. */
internal fun waveMix(familiar: List<QueueEntry>, discoveries: List<QueueEntry>): List<QueueEntry> {
    val known = familiar.mapTo(mutableSetOf()) { it.trackKey() }
    val fresh = discoveries.filter { known.add(it.trackKey()) }
    return buildList {
        repeat(maxOf(familiar.size, fresh.size)) { index ->
            fresh.getOrNull(index)?.let { add(it) }
            familiar.getOrNull(index)?.let { add(it) }
        }
    }
}
