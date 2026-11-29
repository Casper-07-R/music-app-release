package com.koi.backend.innertube

import kotlin.math.max

/**
 * Pure Kotlin similarity, vibe-cohesion, and search relevance ranking engine.
 *
 * Designed so that:
 * 1. Song searches elevate authentic studio versions over unofficial slowed/8D/cover spam
 *    unless the user explicitly searched for those modifiers.
 * 2. Queue and suggestion builders blend YouTube Music's Radio (`RDAMVM`) and Related
 *    ("You might also like") graphs, deduplicate same-song uploads, filter non-music spam,
 *    and space artists cleanly so the resulting queue flows with a cohesive vibe.
 */
object VibeRecommendationEngine {

    private data class ModifierRule(
        val key: String,
        val regex: Regex,
        val isHardSpamByDefault: Boolean
    )

    private val MODIFIER_RULES = listOf(
        ModifierRule("slowed", Regex("""\bslowed\b|\bslowed\s*\+\s*reverb\b|\breverb\b"""), isHardSpamByDefault = true),
        ModifierRule("sped_up", Regex("""\bsped\s*up\b|\bspeed\s*up\b"""), isHardSpamByDefault = true),
        ModifierRule("nightcore", Regex("""\bnightcore\b"""), isHardSpamByDefault = true),
        ModifierRule("8d", Regex("""\b8d\b|\b16d\b|\b3d\s+audio\b"""), isHardSpamByDefault = true),
        ModifierRule("bass_boosted", Regex("""\bbass\s*boosted\b|\bbass\s*boost\b"""), isHardSpamByDefault = true),
        ModifierRule("karaoke", Regex("""\bkaraoke\b"""), isHardSpamByDefault = true),
        ModifierRule("ringtone", Regex("""\bringtone\b"""), isHardSpamByDefault = true),
        ModifierRule("tiktok", Regex("""\btik\s*tok\b"""), isHardSpamByDefault = true),
        ModifierRule("mashup", Regex("""\bmashup\b"""), isHardSpamByDefault = true),
        ModifierRule("extended", Regex("""\bextended(\s+(mix|version|edit))?\b"""), isHardSpamByDefault = false),
        ModifierRule("live", Regex("""\blive\s+(at|from|on|in|session|performance|version)\b|\(live\)|\[live\]"""), isHardSpamByDefault = false),
        ModifierRule("cover", Regex("""\b(cover|piano\s+cover|guitar\s+cover|flute\s+cover|violin\s+cover|bongo\s+cat|8-?bit)\b"""), isHardSpamByDefault = true),
        ModifierRule("remix", Regex("""\bremix\b|\bedit\b"""), isHardSpamByDefault = false),
        ModifierRule("instrumental", Regex("""\binstrumental\b"""), isHardSpamByDefault = false),
        ModifierRule("acoustic", Regex("""\bacoustic\b|\bunplugged\b"""), isHardSpamByDefault = false),
        ModifierRule("lofi", Regex("""\blo-?fi\b|\bchillhop\b"""), isHardSpamByDefault = false)
    )

    private val HARD_GARBAGE_REGEX = Regex(
        """(?i)\b(nursery\s+rhymes|cocomelon|kids\s+songs|dj\s+sound\s+check|1\s+hour|2\s+hours|full\s+album|reaction|tutorial|episode|podcast|shorts?)\b"""
    )

    private val VIDEO_SUFFIX_REGEX = Regex(
        """(?i)\s*(\(|\[|\|)\s*(?:official\s+)?(?:music\s+|lyric\s+|lyrical\s+|performance\s+|dance\s+)?(?:video|audio|visualizer|mv|hd|4k|explicit|clean|remaster(?:ed)?(?:\s+\d{4})?|radio\s+edit|album\s+version|single\s+version)\s*(\)|\]|$)"""
    )

    private val FEAT_REGEX = Regex("""(?i)\s*(\(|\[)?\b(?:feat\.?|ft\.?|featuring)\b[^)\]]*(\)|\])?""")
    private val NON_ALNUM_REGEX = Regex("""[^\p{L}\p{N}\s]""")
    private val WHITESPACE_REGEX = Regex("""\s+""")

    fun normalizeBaseTitle(title: String): String {
        var cleaned = title.lowercase().trim()
        // Strip bracketed qualifiers repeatedly if nested/adjacent
        repeat(3) {
            cleaned = cleaned.replace(VIDEO_SUFFIX_REGEX, " ")
            cleaned = cleaned.replace(FEAT_REGEX, " ")
        }
        cleaned = cleaned
            .replace(Regex("""\([^)]*\)"""), " ")
            .replace(Regex("""\[[^\]]*\]"""), " ")
            .replace(NON_ALNUM_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        return cleaned.ifEmpty { title.lowercase().trim() }
    }

    fun extractPrimaryArtist(artists: String): String {
        val cleaned = artists
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .trim()
        if (cleaned.isEmpty() || InnerTubeClient.isMissingArtist(cleaned)) return ""
        return cleaned
            .split(Regex("""(?i)\s*(?:,|&|\bfeat\.?\b|\bft\.?\b|\band\b|•)\s*"""))
            .firstOrNull { it.isNotBlank() }
            ?.lowercase()
            ?.trim()
            .orEmpty()
    }

    fun extractAllArtistsNormalized(artists: String): Set<String> {
        val cleaned = artists
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .trim()
        if (cleaned.isEmpty() || InnerTubeClient.isMissingArtist(cleaned)) return emptySet()
        return cleaned
            .split(Regex("""(?i)\s*(?:,|&|\bfeat\.?\b|\bft\.?\b|•)\s*"""))
            .map { it.lowercase().trim() }
            .filter { it.isNotEmpty() && !InnerTubeClient.isMissingArtist(it) }
            .toSet()
    }

    fun isSameTrackSignature(a: SongItem, b: SongItem): Boolean {
        if (a.videoId.isNotBlank() && a.videoId == b.videoId) return true
        val normA = normalizeBaseTitle(a.title)
        val normB = normalizeBaseTitle(b.title)
        if (normA.isEmpty() || normB.isEmpty() || normA != normB) return false
        val artistsA = extractAllArtistsNormalized(a.artists)
        val artistsB = extractAllArtistsNormalized(b.artists)
        if (artistsA.isEmpty() || artistsB.isEmpty()) return true
        return artistsA.intersect(artistsB).isNotEmpty()
    }

    private fun extractActiveModifierKeys(text: String): Set<String> {
        val lower = text.lowercase()
        return MODIFIER_RULES.filter { it.regex.containsMatchIn(lower) }.map { it.key }.toSet()
    }

    private fun isUnofficialMashupTitle(title: String, seedOrQueryText: String): Boolean {
        val lowerTitle = title.lowercase()
        val lowerSeed = seedOrQueryText.lowercase()
        if (lowerSeed.contains("mashup") || lowerSeed.contains(" x ")) return false
        return Regex("""\b\w+\s+x\s+\w+\b""").containsMatchIn(lowerTitle) &&
            (lowerTitle.contains("edit") || lowerTitle.contains("remix") || lowerTitle.contains("mashup"))
    }

    /**
     * Ranks and cleans song search results so official studio matches lead over
     * unrequested covers, 8D reuploads, slowed+reverb edits, and unrelated noise.
     */
    fun rankAndFilterSearchSongs(query: String, songs: List<SongItem>): List<SongItem> {
        if (songs.isEmpty()) return emptyList()
        val trimmedQuery = query.trim()
        val queryLower = trimmedQuery.lowercase()
        val normQuery = normalizeBaseTitle(trimmedQuery)
        val queryTokens = normQuery.split(" ").filter { it.length >= 2 }.toSet()
        val requestedModifiers = extractActiveModifierKeys(trimmedQuery)

        // First deduplicate by videoId, then keep the cleanest candidate per (baseTitle, primaryArtist, requestedModifiers)
        val scored = songs.distinctBy { it.videoId }.mapIndexed { index, song ->
            val combinedLower = "${song.title} ${song.artists}".lowercase()
            val normTitle = normalizeBaseTitle(song.title)
            val primaryArtist = extractPrimaryArtist(song.artists)
            val songModifiers = extractActiveModifierKeys(combinedLower)
            val matchedRequestedModifiers = songModifiers.intersect(requestedModifiers)
            val unrequestedModifiers = songModifiers - requestedModifiers

            var score = 200.0 - index * 12.0

            // Strong title relevance match (treat exact and base-title match equally so official
            // "Song (feat. Artist)" keeps its search-authority rank over unknown exact-title knockoffs)
            when {
                song.title.equals(trimmedQuery, ignoreCase = true) ||
                    (normTitle == normQuery && normQuery.isNotEmpty()) -> score += 380.0
                normQuery.isNotEmpty() && normTitle.startsWith(normQuery) -> score += 240.0
                normQuery.isNotEmpty() && normTitle.contains(normQuery) -> score += 170.0
                queryTokens.isNotEmpty() -> {
                    val titleTokens = normTitle.split(" ").toSet()
                    val artistTokens = song.artists.lowercase().split(WHITESPACE_REGEX).toSet()
                    val matchedTokens = queryTokens.count { t -> t in titleTokens || t in artistTokens }
                    score += (matchedTokens.toDouble() / queryTokens.size) * 180.0
                }
            }

            // Boost explicit modifier match when user asked for e.g. "slowed", "acoustic", "live"
            if (matchedRequestedModifiers.isNotEmpty()) {
                score += matchedRequestedModifiers.size * 260.0
            }

            // Artist relevance if query mentions artist
            if (primaryArtist.isNotEmpty() && queryLower.contains(primaryArtist)) {
                score += 180.0
            }

            // Missing artist penalty
            if (InnerTubeClient.isMissingArtist(song.artists)) {
                score -= 140.0
            }

            // Penalize hard garbage & unrequested modifiers
            if (HARD_GARBAGE_REGEX.containsMatchIn(combinedLower)) {
                score -= 950.0
            }
            if (isUnofficialMashupTitle(song.title, trimmedQuery)) {
                score -= 900.0
            }
            for (mod in unrequestedModifiers) {
                val rule = MODIFIER_RULES.firstOrNull { it.key == mod }
                score -= if (rule?.isHardSpamByDefault == true) 900.0 else 280.0
            }

            // Slight preference for studio audio over "(Official Video)" / "(Live)"
            if (InnerTubeClient.isVideoOrClip(song.title, song.artists)) {
                score -= 120.0
            }

            val modSig = matchedRequestedModifiers.sorted().joinToString(",")
            Triple(song, score, "$normTitle::$primaryArtist::$modSig" to (normTitle.isNotEmpty() && primaryArtist.isNotEmpty()))
        }

        val sorted = scored.sortedByDescending { it.second }
        val result = mutableListOf<SongItem>()
        val seenSignatures = mutableSetOf<String>()

        for ((song, score, sigInfo) in sorted) {
            // Drop blatant garbage only if we already have legitimate results
            if (score < -300.0 && result.isNotEmpty()) continue
            val (sigKey, hasFullSig) = sigInfo
            if (hasFullSig && !seenSignatures.add(sigKey)) continue
            result.add(song)
        }
        return result.ifEmpty { songs.distinctBy { it.videoId } }
    }

    /**
     * Builds a cohesive, Spotify/YT-Music-quality list of similar songs with a matching vibe
     * from YT Music's Radio (`RDAMVM`), Related ("You might also like"), and optional fallback tracks.
     */
    fun buildVibeRecommendations(
        seed: SongItem,
        radioItems: List<SongItem>,
        relatedItems: List<SongItem>,
        fallbackItems: List<SongItem> = emptyList(),
        excludeVideoIds: Set<String> = emptySet(),
        limit: Int = 40
    ): List<SongItem> {
        val seedModifiers = extractActiveModifierKeys("${seed.title} ${seed.artists}")
        val seedArtists = extractAllArtistsNormalized(seed.artists)
        val seedPrimaryArtist = extractPrimaryArtist(seed.artists)

        data class ScoredCandidate(
            val song: SongItem,
            var score: Double,
            val primaryArtist: String,
            val isFromRelated: Boolean,
            val isFromRadio: Boolean
        )

        val candidatesById = LinkedHashMap<String, ScoredCandidate>()

        fun consider(song: SongItem, baseScore: Double, fromRelated: Boolean, fromRadio: Boolean) {
            if (song.videoId.isBlank()) return
            if (song.videoId == seed.videoId || song.videoId in excludeVideoIds) return
            if (isSameTrackSignature(song, seed)) return

            val combined = "${song.title} ${song.artists}".lowercase()
            if (HARD_GARBAGE_REGEX.containsMatchIn(combined)) return
            if (isUnofficialMashupTitle(song.title, "${seed.title} ${seed.artists}")) return

            val candidateModifiers = extractActiveModifierKeys(combined)
            val unrequested = candidateModifiers - seedModifiers
            // Filter out spam variants (8D, slowed+reverb, karaoke, ringtone, cover, sped up, nightcore)
            // unless the seed track itself carries that modifier.
            if (unrequested.any { key -> MODIFIER_RULES.firstOrNull { it.key == key }?.isHardSpamByDefault == true }) {
                return
            }

            // Skip generic "Unknown Artist" items if we don't need them
            val primaryArtist = extractPrimaryArtist(song.artists)
            val existing = candidatesById[song.videoId]
            if (existing != null) {
                // Combine signals: overlap between Related and Radio is the strongest signal of vibe match!
                val overlapBoost = if (existing.isFromRelated != fromRelated || existing.isFromRadio != fromRadio) 55.0 else 0.0
                val mergedSong = if (existing.song.durationSeconds > 0 || song.durationSeconds <= 0) {
                    existing.song
                } else {
                    existing.song.copy(duration = song.duration, durationSeconds = song.durationSeconds)
                }
                candidatesById[song.videoId] = existing.copy(
                    song = mergedSong,
                    score = max(existing.score, baseScore) + overlapBoost,
                    isFromRelated = existing.isFromRelated || fromRelated,
                    isFromRadio = existing.isFromRadio || fromRadio
                )
                return
            }

            var score = baseScore
            if (InnerTubeClient.isMissingArtist(song.artists)) {
                score -= 45.0
            }
            // Prefer studio audio ("ATV") over "(Official Video)" / "(Live)" variants when deduping
            if (InnerTubeClient.isVideoOrClip(song.title, song.artists)) {
                score -= 22.0
            }
            if (unrequested.isNotEmpty()) {
                score -= 25.0 * unrequested.size
            }

            // Co-artist / collaborator affinity
            val candArtists = extractAllArtistsNormalized(song.artists)
            if (seedArtists.isNotEmpty() && candArtists.intersect(seedArtists).isNotEmpty()) {
                score += 10.0
            }

            candidatesById[song.videoId] = ScoredCandidate(
                song = song,
                score = score,
                primaryArtist = primaryArtist,
                isFromRelated = fromRelated,
                isFromRadio = fromRadio
            )
        }

        relatedItems.forEachIndexed { idx, song ->
            consider(song, baseScore = 125.0 - idx * 2.5, fromRelated = true, fromRadio = false)
        }
        radioItems.forEachIndexed { idx, song ->
            consider(song, baseScore = 110.0 - idx * 1.4, fromRelated = false, fromRadio = true)
        }

        // Only fold in fallback search items if Related + Radio didn't produce enough tracks
        if (candidatesById.size < 12 && fallbackItems.isNotEmpty()) {
            fallbackItems.forEachIndexed { idx, song ->
                consider(song, baseScore = 50.0 - idx * 1.5, fromRelated = false, fromRadio = false)
            }
        }

        if (candidatesById.isEmpty()) return emptyList()

        // Deduplicate same song signature across different uploads (prefer highest score / studio audio)
        val sortedByScore = candidatesById.values.sortedByDescending { it.score }
        val deduped = mutableListOf<ScoredCandidate>()
        val seenSignatures = mutableSetOf<String>()
        for (cand in sortedByScore) {
            val baseTitle = normalizeBaseTitle(cand.song.title)
            val sigKey = if (baseTitle.isNotEmpty() && cand.primaryArtist.isNotEmpty()) {
                "$baseTitle::${cand.primaryArtist}"
            } else {
                cand.song.videoId
            }
            if (seenSignatures.add(sigKey)) {
                deduped.add(cand)
            }
        }

        // Softly cap tracks per artist and space artists so no artist clusters consecutively
        val maxPerArtist = max(3, limit / 6)
        val maxSeedArtist = max(3, limit / 5)
        val remaining = deduped.toMutableList()
        val paced = mutableListOf<SongItem>()
        val artistCounts = HashMap<String, Int>()
        val recentArtists = ArrayDeque<String>()

        while (paced.size < limit && remaining.isNotEmpty()) {
            val lastArtist = recentArtists.lastOrNull()
            // Lookahead: if one artist makes up >= half of remaining tracks, interleave them
            // whenever they aren't the immediate previous artist so they don't cluster at the end.
            val remainingByArtist = remaining
                .filter { it.primaryArtist.isNotEmpty() }
                .groupingBy { it.primaryArtist }
                .eachCount()
            val urgentArtist = remainingByArtist.entries
                .firstOrNull { (artist, remCount) ->
                    artist != lastArtist && remCount >= (remaining.size + 1) / 2
                }?.key

            val urgentIdx = if (urgentArtist != null) {
                remaining.indexOfFirst { it.primaryArtist == urgentArtist }
            } else -1

            // Prefer top-scoring track whose primary artist isn't in the last 2 tracks and is under artist cap
            val idealIdx = remaining.indexOfFirst { cand ->
                val artist = cand.primaryArtist
                if (artist.isEmpty()) return@indexOfFirst true
                val count = artistCounts[artist] ?: 0
                val cap = if (artist == seedPrimaryArtist) maxSeedArtist else maxPerArtist
                artist !in recentArtists && count < cap
            }
            // Otherwise pick top-scoring track not immediately equal to the previous artist
            val chosenIdx = when {
                urgentIdx != -1 -> urgentIdx
                idealIdx != -1 -> idealIdx
                else -> {
                    val notImmediateRepeat = remaining.indexOfFirst { cand ->
                        cand.primaryArtist.isEmpty() || cand.primaryArtist != lastArtist
                    }
                    if (notImmediateRepeat != -1) notImmediateRepeat else 0
                }
            }

            val chosen = remaining.removeAt(chosenIdx)
            paced.add(chosen.song)
            if (chosen.primaryArtist.isNotEmpty()) {
                artistCounts[chosen.primaryArtist] = (artistCounts[chosen.primaryArtist] ?: 0) + 1
                recentArtists.addLast(chosen.primaryArtist)
                while (recentArtists.size > 2) {
                    recentArtists.removeFirst()
                }
            }
        }

        return paced
    }
}
