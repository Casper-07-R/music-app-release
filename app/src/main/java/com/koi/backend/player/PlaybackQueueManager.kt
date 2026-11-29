package com.koi.backend.player

import com.koi.backend.innertube.SongItem
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

data class QueueEntry(
    val uid: String,
    val song: SongItem
)

data class QueueStateSnapshot(
    val entries: List<QueueEntry>,
    val currentIndex: Int,
    val isShuffle: Boolean,
    val unshuffledEntries: List<QueueEntry>
) {
    val queue: List<SongItem> get() = entries.map { it.song }
    val queueEntryIds: List<String> get() = entries.map { it.uid }
    val unshuffledQueue: List<SongItem> get() = unshuffledEntries.map { it.song }
    val currentSong: SongItem? get() = entries.getOrNull(currentIndex)?.song
}

/**
 * Pure Kotlin playback queue and shuffle state machine.
 *
 * Maintains the active playback order (`entries`), the active track cursor (`currentIndex`),
 * and the underlying unshuffled order (`unshuffledEntries`) so that:
 * - Toggling shuffle ON keeps the current track playing at index 0 and shuffles all other tracks
 *   into Up Next in exact play order.
 * - Toggling shuffle OFF restores the original unshuffled order while preserving deletions/additions
 *   and keeping the currently playing track active.
 * - Next/Previous follow the active queue deterministically without repeating tracks mid-cycle.
 * - Reordering, moving to play next, removing, batch editing, clearing, and undoing all keep
 *   `currentIndex` and `unshuffledEntries` consistent.
 */
class PlaybackQueueManager(
    private val random: Random = Random.Default
) {
    private val uidCounter = AtomicLong(1L)

    private var entries: List<QueueEntry> = emptyList()
    private var currentIndex: Int = 0
    private var isShuffle: Boolean = false
    private var unshuffledEntries: List<QueueEntry> = emptyList()
    private var undoSnapshot: QueueStateSnapshot? = null

    val state: QueueStateSnapshot
        get() = QueueStateSnapshot(
            entries = entries,
            currentIndex = currentIndex,
            isShuffle = isShuffle,
            unshuffledEntries = unshuffledEntries
        )

    private fun newEntry(song: SongItem): QueueEntry =
        QueueEntry(uid = "q_${uidCounter.getAndIncrement()}", song = song)

    fun restore(
        queue: List<SongItem>,
        queueIndex: Int,
        isShuffle: Boolean,
        unshuffledQueue: List<SongItem> = emptyList()
    ): QueueStateSnapshot {
        val poolByVideoId = LinkedHashMap<String, ArrayDeque<QueueEntry>>()
        val restoredEntries = queue.map { song ->
            newEntry(song).also { entry ->
                poolByVideoId.getOrPut(song.videoId) { ArrayDeque() }.addLast(entry)
            }
        }
        val restoredUnshuffled = if (unshuffledQueue.isNotEmpty()) {
            val remainingPool = poolByVideoId.mapValues { ArrayDeque(it.value) }
            unshuffledQueue.map { song ->
                remainingPool[song.videoId]?.removeFirstOrNull() ?: newEntry(song)
            }
        } else {
            restoredEntries
        }

        entries = restoredEntries
        unshuffledEntries = restoredUnshuffled
        this.isShuffle = isShuffle
        currentIndex = if (restoredEntries.isEmpty()) 0 else queueIndex.coerceIn(0, restoredEntries.lastIndex)
        undoSnapshot = null
        return state
    }

    fun playTrack(song: SongItem, newQueue: List<SongItem> = emptyList()): QueueStateSnapshot {
        undoSnapshot = null
        if (newQueue.isNotEmpty()) {
            val unshuffled = newQueue.map { newEntry(it) }.toMutableList()
            var clickedIndex = unshuffled.indexOfFirst { it.song.videoId == song.videoId }
            if (clickedIndex == -1) {
                unshuffled.add(0, newEntry(song))
                clickedIndex = 0
            }
            unshuffledEntries = unshuffled.toList()
            if (isShuffle) {
                val currentEntry = unshuffled[clickedIndex]
                val others = unshuffled.filterIndexed { index, _ -> index != clickedIndex }.shuffled(random)
                entries = listOf(currentEntry) + others
                currentIndex = 0
            } else {
                entries = unshuffled.toList()
                currentIndex = clickedIndex
            }
        } else if (entries.isEmpty()) {
            val entry = newEntry(song)
            entries = listOf(entry)
            unshuffledEntries = listOf(entry)
            currentIndex = 0
        } else {
            val existingIndex = entries.indexOfFirst { it.song.videoId == song.videoId }
            if (existingIndex != -1) {
                currentIndex = existingIndex
            } else {
                val entry = newEntry(song)
                entries = entries + entry
                unshuffledEntries = unshuffledEntries + entry
                currentIndex = entries.lastIndex
            }
        }
        return state
    }

    fun playShuffled(songs: List<SongItem>): QueueStateSnapshot {
        if (songs.isEmpty()) return state
        undoSnapshot = null
        val unshuffled = songs.map { newEntry(it) }
        isShuffle = true
        unshuffledEntries = unshuffled
        entries = unshuffled.shuffled(random)
        currentIndex = 0
        return state
    }

    fun selectQueueIndex(index: Int): QueueStateSnapshot? {
        if (index !in entries.indices) return null
        currentIndex = index
        return state
    }

    fun advanceNext(): QueueStateSnapshot? {
        if (entries.isEmpty()) return null
        val cur = currentIndex.coerceIn(0, entries.lastIndex)
        if (entries.size == 1) {
            currentIndex = 0
            return state
        }
        if (cur < entries.lastIndex) {
            currentIndex = cur + 1
            return state
        }
        // Reached end of queue
        if (isShuffle) {
            val lastUid = entries[cur].uid
            val nextCycle = entries.shuffled(random).toMutableList()
            if (nextCycle.first().uid == lastUid && nextCycle.size > 1) {
                val swapIdx = random.nextInt(1, nextCycle.size)
                val tmp = nextCycle[0]
                nextCycle[0] = nextCycle[swapIdx]
                nextCycle[swapIdx] = tmp
            }
            entries = nextCycle
            currentIndex = 0
        } else {
            currentIndex = 0
        }
        return state
    }

    fun movePrevious(): QueueStateSnapshot? {
        if (entries.isEmpty()) return null
        val cur = currentIndex.coerceIn(0, entries.lastIndex)
        currentIndex = if (cur > 0) cur - 1 else entries.lastIndex
        return state
    }

    fun toggleShuffle(): QueueStateSnapshot {
        if (!isShuffle) {
            isShuffle = true
            if (entries.isNotEmpty()) {
                unshuffledEntries = entries.toList()
                if (entries.size > 1) {
                    val cur = currentIndex.coerceIn(0, entries.lastIndex)
                    val currentEntry = entries[cur]
                    val others = entries.filterIndexed { idx, _ -> idx != cur }.shuffled(random)
                    entries = listOf(currentEntry) + others
                    currentIndex = 0
                }
            } else {
                unshuffledEntries = emptyList()
                currentIndex = 0
            }
        } else {
            isShuffle = false
            if (entries.isNotEmpty()) {
                val cur = currentIndex.coerceIn(0, entries.lastIndex)
                val currentEntry = entries[cur]
                val activeUids = entries.map { it.uid }.toSet()
                val restoredFromUnshuffled = unshuffledEntries.filter { it.uid in activeUids }
                val restoredUids = restoredFromUnshuffled.map { it.uid }.toSet()
                val missingFromUnshuffled = entries.filter { it.uid !in restoredUids }
                val restored = (restoredFromUnshuffled + missingFromUnshuffled).ifEmpty { entries }
                entries = restored
                unshuffledEntries = restored
                currentIndex = restored.indexOfFirst { it.uid == currentEntry.uid }.let { if (it >= 0) it else 0 }
            } else {
                unshuffledEntries = emptyList()
                currentIndex = 0
            }
        }
        return state
    }

    fun reshuffleUpcoming(): QueueStateSnapshot {
        if (entries.size <= 1) return state
        if (!isShuffle) {
            isShuffle = true
            unshuffledEntries = entries.toList()
        }
        val cur = currentIndex.coerceIn(0, entries.lastIndex)
        val upcoming = entries.drop(cur + 1)
        if (upcoming.size >= 2) {
            var candidate = upcoming.shuffled(random)
            var attempts = 0
            while (candidate == upcoming && attempts < 6) {
                candidate = upcoming.shuffled(random)
                attempts++
            }
            entries = entries.take(cur + 1) + candidate
        } else if (entries.size >= 3) {
            val currentEntry = entries[cur]
            val others = entries.filterIndexed { idx, _ -> idx != cur }
            var candidate = others.shuffled(random)
            var attempts = 0
            while (candidate == others && attempts < 6) {
                candidate = others.shuffled(random)
                attempts++
            }
            entries = listOf(currentEntry) + candidate
            currentIndex = 0
        }
        return state
    }

    fun moveItem(fromIndex: Int, toIndex: Int): Boolean {
        if (fromIndex !in entries.indices || toIndex !in entries.indices || fromIndex == toIndex) {
            return false
        }
        val currentUid = entries.getOrNull(currentIndex)?.uid
        val mutable = entries.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        entries = mutable
        if (currentUid != null) {
            currentIndex = entries.indexOfFirst { it.uid == currentUid }.coerceAtLeast(0)
        }
        if (!isShuffle) {
            unshuffledEntries = entries
        }
        return true
    }

    fun moveToPlayNext(index: Int): Boolean {
        if (entries.isEmpty() || index !in entries.indices || index == currentIndex) return false
        val targetIndex = if (index < currentIndex) {
            currentIndex
        } else {
            (currentIndex + 1).coerceAtMost(entries.lastIndex)
        }
        if (targetIndex == index) return false
        return moveItem(index, targetIndex)
    }

    fun moveToEnd(index: Int): Boolean {
        if (entries.isEmpty() || index !in entries.indices || index == currentIndex) return false
        val targetIndex = entries.lastIndex
        if (index == targetIndex) return false
        return moveItem(index, targetIndex)
    }

    fun moveIndicesToPlayNext(indices: Set<Int>): Int {
        if (entries.isEmpty() || indices.isEmpty()) return 0
        val validIndices = indices.filter { it in entries.indices && it != currentIndex }.sorted()
        if (validIndices.isEmpty()) return 0
        val currentUid = entries[currentIndex].uid
        val selectedSet = validIndices.toSet()
        val selectedEntries = validIndices.map { entries[it] }
        val remaining = entries.filterIndexed { idx, _ -> idx !in selectedSet }.toMutableList()
        val newCur = remaining.indexOfFirst { it.uid == currentUid }.coerceAtLeast(0)
        remaining.addAll(newCur + 1, selectedEntries)
        entries = remaining
        currentIndex = newCur
        if (!isShuffle) {
            unshuffledEntries = entries
        }
        return selectedEntries.size
    }

    fun removeAt(index: Int): SongItem? {
        if (index !in entries.indices || index == currentIndex) return null
        undoSnapshot = state
        val removed = entries[index]
        val currentUid = entries.getOrNull(currentIndex)?.uid
        entries = entries.toMutableList().apply { removeAt(index) }
        if (currentUid != null) {
            currentIndex = entries.indexOfFirst { it.uid == currentUid }.coerceAtLeast(0)
        }
        unshuffledEntries = unshuffledEntries.filter { it.uid != removed.uid }
        return removed.song
    }

    fun removeIndices(indices: Set<Int>): List<SongItem> {
        if (entries.isEmpty() || indices.isEmpty()) return emptyList()
        val validIndices = indices.filter { it in entries.indices && it != currentIndex }.sorted()
        if (validIndices.isEmpty()) return emptyList()
        undoSnapshot = state
        val removedEntries = validIndices.map { entries[it] }
        val removedUids = removedEntries.map { it.uid }.toSet()
        val currentUid = entries.getOrNull(currentIndex)?.uid
        entries = entries.filter { it.uid !in removedUids }
        if (currentUid != null) {
            currentIndex = entries.indexOfFirst { it.uid == currentUid }.coerceAtLeast(0)
        }
        unshuffledEntries = unshuffledEntries.filter { it.uid !in removedUids }
        return removedEntries.map { it.song }
    }

    fun clearUpcoming(): Int {
        if (entries.size <= 1) return 0
        undoSnapshot = state
        val removedCount = entries.size - 1
        val cur = currentIndex.coerceIn(0, entries.lastIndex)
        val keep = listOf(entries[cur])
        entries = keep
        unshuffledEntries = keep
        currentIndex = 0
        return removedCount
    }

    fun addToEnd(songs: List<SongItem>): Int {
        if (songs.isEmpty()) return 0
        if (entries.isEmpty()) {
            val fresh = songs.distinctBy { it.videoId }.map { newEntry(it) }
            entries = fresh
            unshuffledEntries = fresh
            currentIndex = 0
            return fresh.size
        }
        val upcomingIds = entries.drop(currentIndex + 1).map { it.song.videoId }.toMutableSet()
        val added = mutableListOf<QueueEntry>()
        for (song in songs) {
            if (upcomingIds.add(song.videoId)) {
                added.add(newEntry(song))
            }
        }
        if (added.isEmpty()) return 0
        entries = entries + added
        unshuffledEntries = unshuffledEntries + added
        return added.size
    }

    fun addPlayNext(songs: List<SongItem>): Int {
        if (songs.isEmpty()) return 0
        if (entries.isEmpty()) {
            return addToEnd(songs)
        }
        val cur = currentIndex.coerceIn(0, entries.lastIndex)
        val curUid = entries[cur].uid
        val distinctSongs = songs.distinctBy { it.videoId }

        val prefix = entries.take(cur + 1)
        val remainingUpcoming = entries.drop(cur + 1).toMutableList()
        val insertEntries = mutableListOf<QueueEntry>()
        val unshuffledInsertEntries = mutableListOf<QueueEntry>()

        for (song in distinctSongs) {
            val existingIdx = remainingUpcoming.indexOfFirst { it.song.videoId == song.videoId }
            if (existingIdx != -1) {
                insertEntries.add(remainingUpcoming.removeAt(existingIdx))
            } else {
                val created = newEntry(song)
                insertEntries.add(created)
                unshuffledInsertEntries.add(created)
            }
        }

        entries = prefix + insertEntries + remainingUpcoming

        if (unshuffledInsertEntries.isNotEmpty()) {
            val mutableUnshuffled = unshuffledEntries.toMutableList()
            val curUnshuffledIdx = mutableUnshuffled.indexOfFirst { it.uid == curUid }
            if (curUnshuffledIdx >= 0) {
                mutableUnshuffled.addAll(curUnshuffledIdx + 1, unshuffledInsertEntries)
            } else {
                mutableUnshuffled.addAll(unshuffledInsertEntries)
            }
            unshuffledEntries = mutableUnshuffled
        }
        if (!isShuffle) {
            unshuffledEntries = entries
        }
        return insertEntries.size
    }

    fun undoLastModification(): Boolean {
        val snap = undoSnapshot ?: return false
        undoSnapshot = null
        val currentUid = entries.getOrNull(currentIndex)?.uid
        val snapCurrentUid = snap.entries.getOrNull(snap.currentIndex)?.uid
        if (currentUid != null && currentUid == snapCurrentUid) {
            entries = snap.entries
            currentIndex = snap.currentIndex
            isShuffle = snap.isShuffle
            unshuffledEntries = snap.unshuffledEntries
            return true
        }
        if (entries.isEmpty()) {
            entries = snap.entries
            currentIndex = snap.currentIndex
            isShuffle = snap.isShuffle
            unshuffledEntries = snap.unshuffledEntries
            return true
        }
        // Track changed while undo was pending: re-insert any missing entries after currentIndex
        val existingUids = entries.map { it.uid }.toSet()
        val missing = snap.entries.filter { it.uid !in existingUids }
        if (missing.isEmpty()) return false
        val insertAt = (currentIndex + 1).coerceAtMost(entries.size)
        val mutable = entries.toMutableList()
        mutable.addAll(insertAt, missing)
        entries = mutable
        val existingUnshuffledUids = unshuffledEntries.map { it.uid }.toSet()
        val missingUnshuffled = snap.unshuffledEntries.filter { it.uid !in existingUnshuffledUids }
        unshuffledEntries = unshuffledEntries + missingUnshuffled
        return true
    }

    fun populateRecommendations(videoId: String, recommendations: List<SongItem>): Boolean {
        if (entries.size > 1) return false
        val currentEntry = entries.firstOrNull() ?: return false
        if (currentEntry.song.videoId != videoId) return false
        val recEntries = recommendations
            .filter { it.videoId != videoId }
            .distinctBy { it.videoId }
            .map { newEntry(it) }
        if (recEntries.isEmpty()) return false
        val combined = listOf(currentEntry) + recEntries
        unshuffledEntries = combined
        entries = if (isShuffle) {
            listOf(currentEntry) + recEntries.shuffled(random)
        } else {
            combined
        }
        currentIndex = 0
        return true
    }

    /**
     * Replaces everything after `currentIndex` with a fresh set of similar-vibe
     * recommendations while keeping the current track playing uninterrupted and
     * preserving earlier playback history.
     */
    fun replaceUpcomingWithRecommendations(videoId: String, recommendations: List<SongItem>): Int {
        if (entries.isEmpty()) return 0
        val cur = currentIndex.coerceIn(0, entries.lastIndex)
        val currentEntry = entries[cur]
        if (currentEntry.song.videoId != videoId) return 0

        val earlierEntries = entries.take(cur)
        val earlierIds = earlierEntries.map { it.song.videoId }.toSet()
        val deduped = recommendations
            .filter { it.videoId != videoId }
            .distinctBy { it.videoId }
        val nonRepeated = deduped.filter { it.videoId !in earlierIds }
        val sourceList = if (nonRepeated.isNotEmpty()) nonRepeated else deduped
        val recEntries = sourceList.map { newEntry(it) }
        if (recEntries.isEmpty()) return 0

        val orderedUpcoming = if (isShuffle) recEntries.shuffled(random) else recEntries
        entries = earlierEntries + currentEntry + orderedUpcoming
        currentIndex = earlierEntries.size

        if (isShuffle) {
            val activePrefixUids = (earlierEntries + currentEntry).map { it.uid }.toSet()
            val preservedPrefix = unshuffledEntries.filter { it.uid in activePrefixUids }
            unshuffledEntries = preservedPrefix + recEntries
        } else {
            unshuffledEntries = entries
        }
        return recEntries.size
    }

    fun updateSongMetadata(updated: SongItem) {
        entries = entries.map { if (it.song.videoId == updated.videoId) it.copy(song = updated) else it }
        unshuffledEntries = unshuffledEntries.map {
            if (it.song.videoId == updated.videoId) it.copy(song = updated) else it
        }
    }
}
