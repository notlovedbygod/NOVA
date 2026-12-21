package org.spotube.spotube.core.audioplayer

import uk.co.caprica.vlcj.player.base.State
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration

class VlcTransitionsTest {
    private val transitions = VlcTransitions()

    private fun finish(index: Int = 0): VlcTransitions.Ticket {
        transitions.request(true)
        transitions.playing()
        return assertNotNull(transitions.finished(index))
    }

    @Test
    fun stoppedBetweenItemsAdvancesOnce() {
        val ticket = finish()
        assertEquals(1, transitions.recover(ticket, 0, 3, LoopState.NONE, State.STOPPED))
        assertNull(transitions.recover(ticket, 0, 3, LoopState.NONE, State.STOPPED))
        assertNull(transitions.finished(1))
    }

    @Test
    fun failedOpenRetriesTheIntendedTrackWithoutSkippingIt() {
        assertEquals(1, transitions.recover(finish(), 1, 3, LoopState.NONE, State.ERROR))
    }

    @Test
    fun bufferingThenErrorRetriesOnlyTheIntendedTrackOnce() {
        val ticket = finish()
        assertNull(transitions.recover(ticket, 1, 3, LoopState.NONE, State.OPENING))
        assertNull(transitions.recover(ticket, 1, 3, LoopState.NONE, State.BUFFERING))
        assertEquals(1, transitions.recover(ticket, 1, 3, LoopState.NONE, State.ERROR))
        assertNull(transitions.recover(ticket, 1, 3, LoopState.NONE, State.ERROR))
    }

    @Test
    fun bufferingThenPlayingDoesNotRestartTheTrack() {
        val ticket = finish()
        assertNull(transitions.recover(ticket, 1, 3, LoopState.NONE, State.BUFFERING))
        transitions.playing()
        assertNull(transitions.recover(ticket, 1, 3, LoopState.NONE, State.ERROR))
    }

    @Test
    fun completedQueueHonorsRepeatMode() {
        assertNull(transitions.recover(finish(1), 1, 2, LoopState.NONE, State.ENDED))
        assertEquals(0, transitions.recover(finish(1), 1, 2, LoopState.ALL, State.ENDED))
        assertEquals(1, transitions.recover(finish(1), 1, 2, LoopState.ONE, State.ENDED))
    }

    @Test
    fun pauseStopOrNewPlaybackCancelPendingAdvance() {
        val ticket = finish()
        transitions.request(false)
        assertNull(transitions.recover(ticket, 0, 3, LoopState.NONE, State.STOPPED))
        transitions.playing() // delayed event after timer pause
        assertNull(transitions.finished(0))
        val replaced = finish()
        transitions.request(true)
        assertNull(transitions.recover(replaced, 0, 3, LoopState.NONE, State.STOPPED))
        val advanced = finish()
        transitions.playing()
        assertNull(transitions.recover(advanced, 1, 3, LoopState.NONE, State.STOPPED))
    }

    @Test
    fun neverInterruptsPlaybackBufferingOrPause() {
        for (state in listOf(State.OPENING, State.PLAYING, State.BUFFERING, State.PAUSED)) {
            assertNull(transitions.recover(finish(), 1, 3, LoopState.NONE, state))
        }
    }

    @Test
    fun localFileUriSelectsCorrectQueueIndex() {
        val file = File("Music/Second song #2.wav").absoluteFile
        val first = MediaItem("First", "", "", Duration.ZERO, "", "https://example.org/audio")
        val items = listOf(first, first.copy(url = file.path))
        assertEquals(1, indexForVlcMrl(items, file.toURI().toASCIIString()))
        assertEquals(0, indexForVlcMrl(items, first.url))
        assertEquals(-1, indexForVlcMrl(items, "file:malformed"))
    }
}
