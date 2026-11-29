package com.koi.ui.components

import androidx.compose.ui.graphics.Color
import com.koi.backend.update.GitHubRelease
import com.koi.ui.theme.AquaticTeal
import com.koi.ui.theme.KoiOrange
import com.koi.ui.theme.SubtleGold
import com.koi.ui.theme.Vermilion
import com.koi.ui.theme.WaterBlue
import java.util.Locale

enum class UpdateFeatureType {
    AUDIO_8D,
    SLEEP_TIMER,
    VISUAL_THEME,
    PERFORMANCE,
    PLAYLIST_CUSTOMIZATION,
    BUG_FIX,
    GENERAL
}

data class UpdateFeatureItem(
    val id: String,
    val type: UpdateFeatureType,
    val categoryLabel: String,
    val badgeColor: Color,
    val title: String,
    val subtitle: String,
    val description: String,
    val tip: String,
    val tag: String = "NEW",
    val highlightMetrics: String? = null
)

object UpdateFeatureParser {

    /**
     * Parses the release changelog into a list of interactive feature pages.
     * Always returns at least 2 distinct, engaging pages so the interactive
     * step-by-step update flow is rich and informative.
     */
    fun parse(release: GitHubRelease): List<UpdateFeatureItem> {
        val body = release.body?.replace("\r\n", "\n")?.trim()
        val parsedItems = mutableListOf<UpdateFeatureItem>()

        if (!body.isNullOrBlank()) {
            var currentHeader = ""
            val lines = body.lines()

            for (rawLine in lines) {
                val line = rawLine.trim()
                if (line.isBlank()) continue

                if (line.startsWith("#")) {
                    currentHeader = line.trimStart('#').trim()
                    continue
                }

                val bulletText = extractBulletText(line)
                if (bulletText != null && bulletText.length >= 3) {
                    val item = buildFeatureItemFromBullet(bulletText, currentHeader, parsedItems.size)
                    parsedItems.add(item)
                }
            }
        }

        return if (parsedItems.size >= 2) {
            parsedItems.take(5)
        } else if (parsedItems.size == 1) {
            val first = parsedItems.first()
            val supplements = getDefaultShowcaseFeatures().filter { it.type != first.type }
            listOf(first) + supplements.take(2)
        } else {
            getDefaultShowcaseFeatures()
        }
    }

    private fun extractBulletText(line: String): String? {
        val trimmed = line.trim()
        return when {
            trimmed.startsWith("* ") -> trimmed.removePrefix("* ").trim()
            trimmed.startsWith("- ") -> trimmed.removePrefix("- ").trim()
            trimmed.startsWith("+ ") -> trimmed.removePrefix("+ ").trim()
            trimmed.startsWith("• ") -> trimmed.removePrefix("• ").trim()
            trimmed.matches(Regex("""^\d+\.\s+.*""")) -> trimmed.replace(Regex("""^\d+\.\s+"""), "").trim()
            else -> null
        }
    }

    private fun buildFeatureItemFromBullet(
        bulletText: String,
        header: String,
        index: Int
    ): UpdateFeatureItem {
        val cleanText = bulletText
            .replace("**", "")
            .replace("__", "")
            .replace("`", "")
            .trim()

        val colonSplit = cleanText.split(Regex("[:–—-]\\s+"), limit = 2)
        val rawTitle = if (colonSplit.size == 2 && colonSplit[0].length in 3..40) {
            colonSplit[0].trim()
        } else {
            cleanText
        }
        val rawDetail = if (colonSplit.size == 2 && colonSplit[0].length in 3..40) {
            colonSplit[1].trim()
        } else {
            ""
        }

        val lowerCombined = "$header $cleanText".lowercase(Locale.ROOT)
        val type = detectType(lowerCombined)

        val categoryLabel = when (type) {
            UpdateFeatureType.AUDIO_8D -> "VINYL & SPATIAL AUDIO"
            UpdateFeatureType.SLEEP_TIMER -> "3-RING SLEEP TIMER"
            UpdateFeatureType.VISUAL_THEME -> "MIDNIGHT & SAKURA UI"
            UpdateFeatureType.PERFORMANCE -> "VIBE & STREAM ENGINE"
            UpdateFeatureType.BUG_FIX -> "OFFLINE & STABILITY"
            UpdateFeatureType.PLAYLIST_CUSTOMIZATION -> "PRO QUEUE & PLAYLISTS"
            UpdateFeatureType.GENERAL -> if (header.isNotBlank()) header.uppercase(Locale.ROOT) else "NEW IN KOI 2.0"
        }

        val badgeColor = when (type) {
            UpdateFeatureType.AUDIO_8D -> KoiOrange
            UpdateFeatureType.SLEEP_TIMER -> SubtleGold
            UpdateFeatureType.VISUAL_THEME -> Vermilion
            UpdateFeatureType.PERFORMANCE -> WaterBlue
            UpdateFeatureType.BUG_FIX -> AquaticTeal
            UpdateFeatureType.PLAYLIST_CUSTOMIZATION -> KoiOrange
            UpdateFeatureType.GENERAL -> KoiOrange
        }

        val tag = when (type) {
            UpdateFeatureType.AUDIO_8D -> "STUDIO"
            UpdateFeatureType.SLEEP_TIMER -> "DIAL"
            UpdateFeatureType.VISUAL_THEME -> "2.0 UI"
            UpdateFeatureType.PERFORMANCE -> "FAST"
            UpdateFeatureType.BUG_FIX -> "FIXED"
            UpdateFeatureType.PLAYLIST_CUSTOMIZATION -> "PRO"
            UpdateFeatureType.GENERAL -> "NEW"
        }

        val title = formatTitle(rawTitle, type)
        val description = if (rawDetail.isNotBlank()) {
            rawDetail
        } else {
            getDefaultDescriptionForType(type, rawTitle)
        }

        return UpdateFeatureItem(
            id = "feature_$index",
            type = type,
            categoryLabel = categoryLabel,
            badgeColor = badgeColor,
            title = title,
            subtitle = getDefaultSubtitleForType(type),
            description = description,
            tip = getDefaultTipForType(type),
            tag = tag,
            highlightMetrics = null
        )
    }

    private fun detectType(text: String): UpdateFeatureType {
        return when {
            text.contains("8d") || text.contains("16d") || text.contains("surround") ||
                text.contains("binaural") || text.contains("equalizer") || text.contains("dsp") ||
                text.contains("bass") || text.contains("audio quality") || text.contains("spatial") ->
                UpdateFeatureType.AUDIO_8D

            text.contains("sleep") || text.contains("timer") || text.contains("bedtime") ||
                text.contains("fade out") || text.contains("fade-out") ->
                UpdateFeatureType.SLEEP_TIMER

            text.contains("fix") || text.contains("crash") || text.contains("bug") ||
                text.contains("error") || text.contains("freeze") || text.contains("resolve") ||
                text.contains("stability") ->
                UpdateFeatureType.BUG_FIX

            text.contains("speed") || text.contains("buffer") || text.contains("latency") ||
                text.contains("performance") || text.contains("battery") || text.contains("memory") ||
                text.contains("fast") || text.contains("optimize") || text.contains("streaming") ||
                text.contains("fallback") || text.contains("network") ->
                UpdateFeatureType.PERFORMANCE

            text.contains("midnight koi") || text.contains("sakura") || text.contains("typography") ||
                text.contains("redesign") || text.contains("accent") || text.contains("theme") ->
                UpdateFeatureType.VISUAL_THEME

            text.contains("playlist") || text.contains("lyrics") || text.contains("lrc") ||
                text.contains("cover") || text.contains("queue") || text.contains("history") ||
                text.contains("profile") || text.contains("vibe") || text.contains("shuffle") ||
                text.contains("arc") ->
                UpdateFeatureType.PLAYLIST_CUSTOMIZATION

            else -> UpdateFeatureType.GENERAL
        }
    }

    private fun formatTitle(raw: String, type: UpdateFeatureType): String {
        val trimmed = raw.trim().replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
        }
        if (trimmed.length > 35) {
            return trimmed.take(35).trimEnd() + "..."
        }
        return when (type) {
            UpdateFeatureType.AUDIO_8D -> if (!trimmed.contains("8D", ignoreCase = true)) "8D Audio: $trimmed" else trimmed
            UpdateFeatureType.SLEEP_TIMER -> if (!trimmed.contains("Timer", ignoreCase = true)) "Sleep Timer: $trimmed" else trimmed
            else -> trimmed
        }
    }

    private fun getDefaultSubtitleForType(type: UpdateFeatureType): String {
        return when (type) {
            UpdateFeatureType.AUDIO_8D -> "Rotating vinyl, dual orbiting Koi & spatial DSP"
            UpdateFeatureType.SLEEP_TIMER -> "Concentric Hours, Minutes & Seconds dial"
            UpdateFeatureType.VISUAL_THEME -> "Midnight Koi & Sakura Daylight across 4 accents"
            UpdateFeatureType.PERFORMANCE -> "Cohesive vibe radio & resilient streaming"
            UpdateFeatureType.BUG_FIX -> "Calm offline banners, recovery & playback polish"
            UpdateFeatureType.PLAYLIST_CUSTOMIZATION -> "Drag-reorder queue, Smart Shuffle & Polar Arc"
            UpdateFeatureType.GENERAL -> "Koi 2.0 experience and visual polish"
        }
    }

    private fun getDefaultDescriptionForType(type: UpdateFeatureType, originalText: String): String {
        return when (type) {
            UpdateFeatureType.AUDIO_8D ->
                "Experience the counter-clockwise gramophone vinyl disc orbited by two independently swimming Koi alongside redesigned 8D/16D Spatial Studio and 10-Band Equalizer sheets."

            UpdateFeatureType.SLEEP_TIMER ->
                "Rotate three concentric rings for Hours, Minutes, and Seconds with tactile haptic ticks, quick presets, and a gentle final-60s fade-out."

            UpdateFeatureType.VISUAL_THEME ->
                "Complete Stitch visual transformation featuring Midnight Koi dark and Sakura Daylight light themes, 4 selectable Koi accents, Playfair Display & Manrope typography, and custom 2dp icons."

            UpdateFeatureType.PERFORMANCE ->
                "Studio-first search ranking filters unrequested slowed, 8D, karaoke, and cover spam while network coverage monitoring and stall fallbacks keep audio flowing smoothly."

            UpdateFeatureType.BUG_FIX ->
                "Resolved: '$originalText'. Added calm offline and playback error recovery banners, safer confirmation dialogs, and 4-step pond onboarding."

            UpdateFeatureType.PLAYLIST_CUSTOMIZATION ->
                "Manage Up Next with drag-and-drop reordering, Smart Shuffle order restoration, multi-select batch editing, Undo snackbars, Similar Vibe queues, and Polar Circular Disc Arc playlists."

            UpdateFeatureType.GENERAL ->
                "$originalText. Crafted for Koi 2.0 with smoother motion, calm editorial surfaces, and improved reliability."
        }
    }

    private fun getDefaultTipForType(type: UpdateFeatureType): String {
        return when (type) {
            UpdateFeatureType.AUDIO_8D -> "Pro Tip: Tap the Spatial Studio chip on Home or Now Playing to switch Stereo, 8D, and 16D."
            UpdateFeatureType.SLEEP_TIMER -> "Pro Tip: Drag any ring on the 3-ring clock dial in Settings or Now Playing to set your fade timer."
            UpdateFeatureType.VISUAL_THEME -> "Pro Tip: Switch between Midnight Koi, Sakura Day, and 4 Koi accents anytime in Settings."
            UpdateFeatureType.PERFORMANCE -> "Pro Tip: Playing any Search track builds a Similar Vibe queue from Song Radio & Related graphs."
            UpdateFeatureType.BUG_FIX -> "Pro Tip: Enable unrestricted background playback in Settings for uninterrupted listening."
            UpdateFeatureType.PLAYLIST_CUSTOMIZATION -> "Pro Tip: Open Now Playing → Queue to drag tracks, reshuffle, or queue from Favorites & Offline."
            UpdateFeatureType.GENERAL -> "Pro Tip: Replay the interactive tour or 4-step onboarding anytime from Settings."
        }
    }

    /**
     * Default spotlight features shown when release notes are brief or empty.
     */
    fun getDefaultShowcaseFeatures(): List<UpdateFeatureItem> {
        return listOf(
            UpdateFeatureItem(
                id = "showcase_8d",
                type = UpdateFeatureType.AUDIO_8D,
                categoryLabel = "VINYL & SPATIAL AUDIO",
                badgeColor = KoiOrange,
                title = "Vinyl Player & 8D Spatial UI",
                subtitle = "Rotating record, dual orbiting Koi & DSP studio",
                description = "Enjoy a counter-clockwise vinyl record orbited by two swimming Koi fish, paired with redesigned Spatial 8D/16D Studio and 10-Band Equalizer sheets.",
                tip = "Pro Tip: Tap the Spatial Studio chip on Home or Now Playing to switch Stereo, 8D, and 16D.",
                tag = "STUDIO"
            ),
            UpdateFeatureItem(
                id = "showcase_timer",
                type = UpdateFeatureType.SLEEP_TIMER,
                categoryLabel = "3-RING SLEEP TIMER",
                badgeColor = SubtleGold,
                title = "3-Ring Rotating Sleep Timer",
                subtitle = "Concentric Hours, Minutes & Seconds dial",
                description = "Rotate concentric rings for Hours, Minutes, and Seconds with tactile haptic ticks, quick duration presets, and gentle fade-out over the final minute.",
                tip = "Pro Tip: Drag any ring on the 3-ring clock dial in Settings or Now Playing to set your fade timer.",
                tag = "DIAL"
            ),
            UpdateFeatureItem(
                id = "showcase_themes",
                type = UpdateFeatureType.VISUAL_THEME,
                categoryLabel = "MIDNIGHT & SAKURA UI",
                badgeColor = Vermilion,
                title = "Midnight Koi & Sakura Themes",
                subtitle = "Dual dark & daylight ponds across 4 accents",
                description = "Complete visual redesign across all 16 screens with Playfair Display headings, Manrope UI typography, custom 2dp vector iconography, and 4 Koi accents.",
                tip = "Pro Tip: Switch between Midnight Koi, Sakura Day, and 4 Koi accents anytime in Settings.",
                tag = "2.0 UI"
            ),
            UpdateFeatureItem(
                id = "showcase_queue_vibe",
                type = UpdateFeatureType.PLAYLIST_CUSTOMIZATION,
                categoryLabel = "PRO QUEUE & VIBE RADIO",
                badgeColor = AquaticTeal,
                title = "Pro Queue & Similar Vibe Radio",
                subtitle = "Drag reorder, Smart Shuffle & clean search",
                description = "Drag-and-drop queue reordering, Smart Shuffle that preserves unshuffled order, Undo support, Polar Disc Arc playlists, and studio-first Similar Vibe queues.",
                tip = "Pro Tip: Open Now Playing → Queue to drag tracks, reshuffle, or build a Similar Vibe queue.",
                tag = "PRO"
            )
        )
    }
}
