package com.koi.backend.player

import com.koi.backend.innertube.SongItem
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class PlaybackQueueManagerTest {

    private fun song(id: String, title: String = "Song $id"): SongItem =
        SongItem(videoId = id, title = title, artists = "Artist $id", durationSeconds = 180)

    private val sampleSongs = listOf(
        song("v1", "One"),
        song("v2", "Two"),
        song("v3", "Three"),
        song("v4", "Four"),
        song("v5", "Five")
    )

    @Test
    fun toggleShuffleOnAndOff_preservesCurrentTrackAndRestoresOriginalOrder() {
        val manager = PlaybackQueueManager(Random(42))
        manager.playTrack(sampleSongs[2], sampleSongs) // playing v3 at index 2

        assertFalse(manager.state.isShuffle)
        assertEquals(2, manager.state.currentIndex)
        assertEquals("v3", manager.state.currentSong?.videoId)

        // Toggle shuffle ON
        val shuffled = manager.toggleShuffle()
        assertTrue(shuffled.isShuffle)
        assertEquals(0, shuffled.currentIndex)
        assertEquals("v3", shuffled.currentSong?.videoId)
        assertEquals(sampleSongs.map { it.videoId }.toSet(), shuffled.queue.map { it.videoId }.toSet())
        assertEquals(sampleSongs.size, shuffled.queue.size)
        // Unshuffled order should still be preserved
        assertEquals(sampleSongs.map { it.videoId }, shuffled.unshuffledQueue.map { it.videoId })

        // Skip forward in shuffled queue to some other track
        val next = manager.advanceNext()!!
        val playingAfterNextId = next.currentSong!!.videoId
        assertEquals(1, next.currentIndex)
        assertNotEquals("v3", playingAfterNextId)

        // Toggle shuffle OFF: should restore original order and keep playingAfterNextId active
        val unshuffled = manager.toggleShuffle()
        assertFalse(unshuffled.isShuffle)
        assertEquals(sampleSongs.map { it.videoId }, unshuffled.queue.map { it.videoId })
        assertEquals(playingAfterNextId, unshuffled.currentSong?.videoId)
        assertEquals(sampleSongs.indexOfFirst { it.videoId == playingAfterNextId }, unshuffled.currentIndex)
    }

    @Test
    fun advanceNextAndMovePrevious_followExactShuffledQueueOrderWithoutMidCycleRepeats() {
        val manager = PlaybackQueueManager(Random(7))
        manager.playShuffled(sampleSongs)

        val initial = manager.state
        assertTrue(initial.isShuffle)
        assertEquals(0, initial.currentIndex)
        val expectedCycleOrder = initial.queue.map { it.videoId }
        assertEquals(5, expectedCycleOrder.toSet().size)

        // Walk forward through the entire shuffled cycle
        val playedOrder = mutableListOf(initial.currentSong!!.videoId)
        for (step in 1 until sampleSongs.size) {
            val next = manager.advanceNext()!!
            assertEquals(step, next.currentIndex)
            assertEquals(expectedCycleOrder, next.queue.map { it.videoId })
            playedOrder.add(next.currentSong!!.videoId)
        }
        assertEquals(expectedCycleOrder, playedOrder)

        // Stepping backwards follows exact reverse playback history
        val prev1 = manager.movePrevious()!!
        assertEquals(sampleSongs.size - 2, prev1.currentIndex)
        assertEquals(expectedCycleOrder[sampleSongs.size - 2], prev1.currentSong?.videoId)

        // Advance back to end and trigger next cycle reshuffle
        manager.advanceNext()
        val lastTrackBeforeLoop = manager.state.currentSong!!.videoId
        val nextCycle = manager.advanceNext()!!
        assertEquals(0, nextCycle.currentIndex)
        assertNotEquals(lastTrackBeforeLoop, nextCycle.currentSong?.videoId)
        assertEquals(sampleSongs.map { it.videoId }.toSet(), nextCycle.queue.map { it.videoId }.toSet())
    }

    @Test
    fun playTrackWithNewQueueWhileShuffleActive_shufflesNewQueueWithClickedTrackFirst() {
        val manager = PlaybackQueueManager(Random(123))
        manager.toggleShuffle()
        assertTrue(manager.state.isShuffle)

        val snap = manager.playTrack(sampleSongs[3], sampleSongs) // v4
        assertTrue(snap.isShuffle)
        assertEquals(0, snap.currentIndex)
        assertEquals("v4", snap.currentSong?.videoId)
        assertEquals(sampleSongs.map { it.videoId }.toSet(), snap.queue.map { it.videoId }.toSet())
        assertEquals(sampleSongs.map { it.videoId }, snap.unshuffledQueue.map { it.videoId })
    }

    @Test
    fun selectQueueIndex_playsTrackWithoutScramblingShuffledOrder() {
        val manager = PlaybackQueueManager(Random(99))
        manager.playShuffled(sampleSongs)
        val originalShuffledIds = manager.state.queue.map { it.videoId }

        val afterSelect = manager.selectQueueIndex(3)!!
        assertEquals(3, afterSelect.currentIndex)
        assertEquals(originalShuffledIds, afterSelect.queue.map { it.videoId })
        assertEquals(originalShuffledIds[3], afterSelect.currentSong?.videoId)
    }

    @Test
    fun reshuffleUpcoming_changesUpcomingOrderWhileKeepingCurrentAndHistory() {
        val manager = PlaybackQueueManager(Random(5))
        manager.playShuffled(sampleSongs)
        manager.advanceNext() // now at index 1
        val before = manager.state
        val historyPrefix = before.queue.take(2).map { it.videoId }
        val upcomingBefore = before.queue.drop(2).map { it.videoId }

        val after = manager.reshuffleUpcoming()
        assertEquals(1, after.currentIndex)
        assertEquals(historyPrefix, after.queue.take(2).map { it.videoId })
        assertEquals(upcomingBefore.toSet(), after.queue.drop(2).map { it.videoId }.toSet())
        assertNotEquals(upcomingBefore, after.queue.drop(2).map { it.videoId })
    }

    @Test
    fun moveItem_updatesQueueOrderAndAdjustsCurrentIndexAcrossBoundary() {
        val manager = PlaybackQueueManager()
        manager.playTrack(sampleSongs[2], sampleSongs) // [v1, v2, v3(cur=2), v4, v5]

        // Move v5 (4) to before current (1) -> [v1, v5, v2, v3(cur=3), v4]
        assertTrue(manager.moveItem(4, 1))
        assertEquals(listOf("v1", "v5", "v2", "v3", "v4"), manager.state.queue.map { it.videoId })
        assertEquals(3, manager.state.currentIndex)
        assertEquals("v3", manager.state.currentSong?.videoId)

        // Move v1 (0) to after current (4) -> [v5, v2, v3(cur=2), v4, v1]
        assertTrue(manager.moveItem(0, 4))
        assertEquals(listOf("v5", "v2", "v3", "v4", "v1"), manager.state.queue.map { it.videoId })
        assertEquals(2, manager.state.currentIndex)
        assertEquals("v3", manager.state.currentSong?.videoId)
    }

    @Test
    fun moveToPlayNextAndMoveToEnd_workForBothEarlierAndLaterTracks() {
        val manager = PlaybackQueueManager()
        manager.playTrack(sampleSongs[2], sampleSongs) // [v1, v2, v3(cur=2), v4, v5]

        // Earlier track v1 (0) -> right after v3 (cur=2) => [v2, v3(cur=1), v1, v4, v5]
        assertTrue(manager.moveToPlayNext(0))
        assertEquals(listOf("v2", "v3", "v1", "v4", "v5"), manager.state.queue.map { it.videoId })
        assertEquals(1, manager.state.currentIndex)

        // Later track v5 (4) -> right after v3 (cur=1) => [v2, v3(cur=1), v5, v1, v4]
        assertTrue(manager.moveToPlayNext(4))
        assertEquals(listOf("v2", "v3", "v5", "v1", "v4"), manager.state.queue.map { it.videoId })
        assertEquals(1, manager.state.currentIndex)

        // Move v5 (2) to end => [v2, v3(cur=1), v1, v4, v5]
        assertTrue(manager.moveToEnd(2))
        assertEquals(listOf("v2", "v3", "v1", "v4", "v5"), manager.state.queue.map { it.videoId })
        assertEquals(1, manager.state.currentIndex)
    }

    @Test
    fun editsWhileShuffled_syncUnshuffledOrderCleanly() {
        val manager = PlaybackQueueManager(Random(11))
        manager.playTrack(sampleSongs[0], sampleSongs) // [v1(cur), v2, v3, v4, v5]
        manager.toggleShuffle()

        val v2Index = manager.state.queue.indexOfFirst { it.videoId == "v2" }
        assertNotNull(manager.removeAt(v2Index))

        val addedSong = song("v6", "Six")
        assertEquals(1, manager.addToEnd(listOf(addedSong)))

        val playNextSong = song("v7", "Seven")
        assertEquals(1, manager.addPlayNext(listOf(playNextSong)))
        assertEquals("v7", manager.state.queue[1].videoId)

        // Turn shuffle OFF: v2 stays deleted, v6 and v7 remain present!
        val unshuffled = manager.toggleShuffle()
        assertFalse(unshuffled.isShuffle)
        assertFalse(unshuffled.queue.any { it.videoId == "v2" })
        assertEquals(listOf("v1", "v7", "v3", "v4", "v5", "v6"), unshuffled.queue.map { it.videoId })
        assertEquals("v1", unshuffled.currentSong?.videoId)
    }

    @Test
    fun addPlayNext_promotesExistingUpcomingTrackWithoutDuplicating() {
        val manager = PlaybackQueueManager()
        manager.playTrack(sampleSongs[0], sampleSongs) // [v1(cur=0), v2, v3, v4, v5]

        manager.addPlayNext(listOf(sampleSongs[3])) // v4 promoted from index 3 to index 1
        assertEquals(listOf("v1", "v4", "v2", "v3", "v5"), manager.state.queue.map { it.videoId })
    }

    @Test
    fun batchRemoveAndUndo_restoreExactQueueAndHandleTrackAdvance() {
        val manager = PlaybackQueueManager()
        manager.playTrack(sampleSongs[1], sampleSongs) // [v1, v2(cur=1), v3, v4, v5]

        val removed = manager.removeIndices(setOf(0, 3)) // remove v1 and v4
        assertEquals(listOf("v1", "v4"), removed.map { it.videoId })
        assertEquals(listOf("v2", "v3", "v5"), manager.state.queue.map { it.videoId })
        assertEquals(0, manager.state.currentIndex)

        assertTrue(manager.undoLastModification())
        assertEquals(listOf("v1", "v2", "v3", "v4", "v5"), manager.state.queue.map { it.videoId })
        assertEquals(1, manager.state.currentIndex)

        // Clear upcoming, then advance/simulate change before undo
        val clearedCount = manager.clearUpcoming()
        assertEquals(4, clearedCount)
        assertEquals(listOf("v2"), manager.state.queue.map { it.videoId })
        assertTrue(manager.undoLastModification())
        assertEquals(listOf("v1", "v2", "v3", "v4", "v5"), manager.state.queue.map { it.videoId })
    }

    @Test
    fun moveIndicesToPlayNext_groupsSelectedTracksRightAfterCurrent() {
        val manager = PlaybackQueueManager()
        manager.playTrack(sampleSongs[1], sampleSongs) // [v1(0), v2(cur=1), v3(2), v4(3), v5(4)]

        val count = manager.moveIndicesToPlayNext(setOf(0, 4)) // v1 and v5
        assertEquals(2, count)
        assertEquals(listOf("v2", "v1", "v5", "v3", "v4"), manager.state.queue.map { it.videoId })
        assertEquals(0, manager.state.currentIndex)
    }

    @Test
    fun populateRecommendations_shufflesRecommendedTracksWhenShuffleIsActive() {
        val manager = PlaybackQueueManager(Random(9))
        manager.toggleShuffle()
        manager.playTrack(sampleSongs[0])
        assertEquals(1, manager.state.queue.size)

        val recs = sampleSongs.drop(1)
        assertTrue(manager.populateRecommendations("v1", recs))
        assertEquals("v1", manager.state.queue.first().videoId)
        assertEquals(0, manager.state.currentIndex)
        assertEquals(sampleSongs.map { it.videoId }.toSet(), manager.state.queue.map { it.videoId }.toSet())
        assertEquals(sampleSongs.map { it.videoId }, manager.state.unshuffledQueue.map { it.videoId })
    }

    @Test
    fun restore_preservesShuffleAndUnshuffledOrderAcrossRestarts() {
        val manager = PlaybackQueueManager(Random(17))
        val shuffledOrder = listOf(sampleSongs[2], sampleSongs[4], sampleSongs[0], sampleSongs[3], sampleSongs[1])
        val restored = manager.restore(
            queue = shuffledOrder,
            queueIndex = 0,
            isShuffle = true,
            unshuffledQueue = sampleSongs
        )
        assertTrue(restored.isShuffle)
        assertEquals("v3", restored.currentSong?.videoId)

        val toggledOff = manager.toggleShuffle()
        assertFalse(toggledOff.isShuffle)
        assertEquals(sampleSongs.map { it.videoId }, toggledOff.queue.map { it.videoId })
        assertEquals(2, toggledOff.currentIndex)
        assertEquals("v3", toggledOff.currentSong?.videoId)
    }

    @Test
    fun reshuffleUpcoming_atEndOfShuffledQueue_reshufflesAllOtherTracksAfterCurrent() {
        val manager = PlaybackQueueManager(Random(31))
        manager.playShuffled(sampleSongs)
        repeat(4) { manager.advanceNext() } // now at last index (4)
        val curSongId = manager.state.currentSong!!.videoId

        val reshuffled = manager.reshuffleUpcoming()
        assertTrue(reshuffled.isShuffle)
        assertEquals(0, reshuffled.currentIndex)
        assertEquals(curSongId, reshuffled.currentSong?.videoId)
        assertEquals(sampleSongs.map { it.videoId }.toSet(), reshuffled.queue.map { it.videoId }.toSet())
    }

    @Test
    fun reorderWhileShuffled_persistsInShuffledQueueAndStillRestoresUnshuffledOnToggleOff() {
        val manager = PlaybackQueueManager(Random(55))
        manager.playTrack(sampleSongs[0], sampleSongs) // [v1..v5]
        manager.toggleShuffle()

        val initialShuffled = manager.state.queue.map { it.videoId }
        // Move last upcoming track to play next (index 1)
        assertTrue(manager.moveToPlayNext(4))
        assertEquals(initialShuffled[4], manager.state.queue[1].videoId)

        val unshuffled = manager.toggleShuffle()
        assertFalse(unshuffled.isShuffle)
        assertEquals(sampleSongs.map { it.videoId }, unshuffled.queue.map { it.videoId })
        assertEquals(0, unshuffled.currentIndex)
    }

    @Test
    fun replaceUpcomingWithRecommendations_keepsCurrentAndHistoryAndReplacesUpcoming() {
        val manager = PlaybackQueueManager(Random(42))
        manager.playTrack(sampleSongs[1], sampleSongs) // [v1, v2(cur=1), v3, v4, v5]

        val recs = listOf(
            sampleSongs[1], // current seed should be skipped
            sampleSongs[0], // already in earlier history should be skipped when fresh tracks exist
            song("v6", "Six"),
            song("v7", "Seven"),
            song("v8", "Eight")
        )
        val count = manager.replaceUpcomingWithRecommendations("v2", recs)

        assertEquals(3, count)
        assertEquals(listOf("v1", "v2", "v6", "v7", "v8"), manager.state.queue.map { it.videoId })
        assertEquals(1, manager.state.currentIndex)
        assertEquals("v2", manager.state.currentSong?.videoId)
    }

    @Test
    fun replaceUpcomingWithRecommendations_whileShuffledPreservesShuffleAndUnshuffledSync() {
        val manager = PlaybackQueueManager(Random(15))
        manager.toggleShuffle()
        manager.playTrack(sampleSongs[0], sampleSongs) // cur=0 (v1)

        val recs = listOf(song("v10", "Ten"), song("v11", "Eleven"), song("v12", "Twelve"))
        val count = manager.replaceUpcomingWithRecommendations("v1", recs)

        assertEquals(3, count)
        assertEquals("v1", manager.state.currentSong?.videoId)
        assertEquals(0, manager.state.currentIndex)
        assertEquals(setOf("v1", "v10", "v11", "v12"), manager.state.queue.map { it.videoId }.toSet())

        val unshuffled = manager.toggleShuffle()
        assertFalse(unshuffled.isShuffle)
        assertEquals(listOf("v1", "v10", "v11", "v12"), unshuffled.queue.map { it.videoId })
    }
}
