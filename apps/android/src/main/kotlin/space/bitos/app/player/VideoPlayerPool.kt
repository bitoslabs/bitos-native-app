package space.bitos.app.player

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import space.bitos.core.feed.FeedNote
import kotlin.math.roundToInt

/**
 * Three-slot playback coordinator (FED-002).
 *
 * At most the visible note and its immediate neighbors hold players; only
 * the visible note plays. Slots are keyed by verified event id, so a
 * recomposed page always rebinds by stable identity — a stale page holding a
 * released id simply gets null (the token/lease protection from the
 * architecture doc, expressed by id-keyed lifetimes).
 *
 * Owned by the feed surface composition; releaseAll on dispose. Not a
 * service locator: exactly one pool exists per feed surface.
 *
 * APP-018 functional settings: [canAutoplay] applies the persisted media
 * autoplay policy (always / unmetered-wifi / never), [rateProvider] the
 * persisted playback-rate step and [mutedProvider] the persisted mute
 * memory (APP-007) — all read live so a settings change takes effect on the
 * next reconciliation without rebuilding the pool.
 *
 * Reconciliation is list-based: the caller passes the exact paged note list
 * so a filtered surface (Bitz videos) never resolves neighbor slots against
 * an unfiltered window.
 *
 * FED-004 rendition + failover: each slot resolves its media through
 * [MediaSources.forNote] — the shared rendition pick (tallest fitting the
 * display, ±25% headroom, fallback to the primary URL) plus the imeta
 * mirror chain. An item error walks that candidate list in order; primary
 * first, then mirrors, then lower renditions — mirroring the web's
 * `resolveVideoUrl` failover without ABR (a static pick per slot).
 */
class VideoPlayerPool(
    private val context: Context,
    private val canAutoplay: () -> Boolean = { true },
    private val rateProvider: () -> Float = { 1f },
    private val mutedProvider: () -> Boolean = { false },
    /** APP-018 `bitos_video_quality` (UX U9), read live per reconciliation:
     * AUTO = display-fitting pick, HIGH = tallest rung, LOW = data saver. */
    private val qualityProvider: () -> space.bitos.core.settings.VideoQualitySetting =
        { space.bitos.core.settings.VideoQualitySetting.AUTO },
) {

    /** APP-018 quality preference currently prepared (UX U9). */
    private var currentQuality: space.bitos.core.settings.VideoQualitySetting =
        space.bitos.core.settings.VideoQualitySetting.AUTO

    private val players = LinkedHashMap<String, ExoPlayer>()
    private val mutablePlayers = MutableStateFlow<Map<String, ExoPlayer>>(emptyMap())

    /**
     * Observable id-to-player bindings for native video surfaces. Player
     * preparation happens after composition, so a plain [playerFor] lookup can
     * leave a PlayerView permanently bound to null while audio is already
     * playing. Snapshots publish only when slot identity changes.
     */
    val playerBindings: StateFlow<Map<String, ExoPlayer>> = mutablePlayers.asStateFlow()

    /**
     * FED-004: candidate URLs per note, in failover order. The primary
     * rendition pick leads; remaining entries are walked only on player
     * error. Bounded by the shared parser (≤8 mirrors, ≤8 renditions).
     */
    private val mediaSources = HashMap<String, MediaSources>()

    private var failoverSlot: String? = null
    private var lastVisibleId: String? = null
    private var pausedByLifecycle: Boolean = false
    private var lastAutoplayAllowed: Boolean = true

    /**
     * AUTO quality follows the laid-out display height (dp), matching iOS
     * points. Using a fixed 1920 bucket made high-density 720p-class phones
     * prepare 1440p/2160p rungs they could not visibly benefit from.
     */
    private val displayTargetHeight: Int
        get() = context.resources.displayMetrics.let { metrics ->
            logicalDisplayHeight(metrics.heightPixels, metrics.density)
        }

    /** Reconcile slots with [visibleIndex] ± 1 in [notes] (the paged list). */
    fun update(
        visibleIndex: Int,
        notes: List<FeedNote>,
        /** Sensitive-media gates may prepare the visible slot but must not
         * start audio or video until the reader explicitly reveals it. */
        autoplayAllowed: Boolean = canAutoplay(),
    ) {
        val quality = qualityProvider()
        if (quality != currentQuality) {
            // Preference change: release the bounded slots so this pass
            // re-prepares at the new rung (at most three players rebuilt).
            currentQuality = quality
            players.values.forEach(ExoPlayer::release)
            players.clear()
            mediaSources.clear()
            if (failoverSlot != null) failoverSlot = null
            mutablePlayers.value = emptyMap()
        }
        if (visibleIndex !in notes.indices) {
            players.values.forEach { it.playWhenReady = false }
            return
        }
        val keep = buildList {
            for (index in (visibleIndex - 1)..(visibleIndex + 1)) {
                if (index in notes.indices) add(notes[index])
            }
        }.filter { it.video != null }

        // Release slots outside the window.
        var bindingsChanged = false
        players.keys.toList().forEach { id ->
            if (keep.none { it.id == id }) {
                players.remove(id)?.release()
                bindingsChanged = true
                mediaSources.remove(id)
                if (failoverSlot == id) failoverSlot = null
            }
        }
        // Create missing slots (bounded to keep.size <= 3).
        val muted = mutedProvider()
        keep.forEach { note ->
            if (note.id !in players) {
                val sources = MediaSources.forNote(note, currentQuality, displayTargetHeight)
                mediaSources[note.id] = sources
                players[note.id] = ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(sources.current()))
                    prepare()
                    addListener(failoverListener(note.id))
                }.apply {
                    repeatMode = Player.REPEAT_MODE_ONE
                    volume = if (muted) 0f else 1f
                }
                bindingsChanged = true
            }
        }
        if (bindingsChanged) mutablePlayers.value = players.toMap()
        // Exactly the visible video plays — gated by the autoplay policy.
        val rate = rateProvider()
        val visibleId = notes[visibleIndex].id
        lastVisibleId = visibleId
        lastAutoplayAllowed = autoplayAllowed
        players.forEach { (id, player) ->
            player.playWhenReady = !pausedByLifecycle && id == visibleId && autoplayAllowed
            if (player.playbackParameters.speed != rate) {
                player.setPlaybackSpeed(rate)
            }
            player.volume = if (muted) 0f else 1f
        }
    }

    /**
     * FED-004: on item error, advance to the next candidate URL (mirror or
     * lower rendition) and re-prepare. Marked `@Volatile`-free — all pool
     * entry points are called from the main thread (composition + ExoPlayer
     * application-thread callbacks).
     */
    private fun failoverListener(noteId: String) = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            val sources = mediaSources[noteId] ?: return
            val next = sources.advance() ?: return
            players[noteId]?.let { player ->
                failoverSlot = noteId
                player.setMediaItem(MediaItem.fromUri(next), 0L)
                player.prepare()
                if (player.playWhenReady) player.play()
            }
        }
    }

    fun playerFor(noteId: String): ExoPlayer? = players[noteId]

    /** Per-slot temporary rate multiplier (long-press 2× fast-forward);
     *  null restores the persisted playback-rate setting. */
    private val rateOverrides = HashMap<String, Float>()

    fun setRateOverride(noteId: String, multiplier: Float?) {
        val player = players[noteId] ?: return
        if (multiplier == null) {
            rateOverrides.remove(noteId)
            player.setPlaybackSpeed(rateProvider())
        } else {
            rateOverrides[noteId] = multiplier
            player.setPlaybackSpeed(rateProvider() * multiplier)
        }
    }

    /** Apply the mute memory immediately (settings change, not just at reconcile). */
    fun applyMuted(muted: Boolean) {
        players.values.forEach { it.volume = if (muted) 0f else 1f }
    }

    fun togglePlay(noteId: String) {
        players[noteId]?.let { player ->
            if (player.isPlaying) player.pause() else player.play()
        }
    }

    /** Seek [noteId]'s slot by [deltaMs], clamped to the prepared media. */
    fun seekBy(noteId: String, deltaMs: Long) {
        val player = players[noteId] ?: return
        val duration = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
        player.seekTo((player.currentPosition + deltaMs).coerceIn(0L, duration))
    }

    /** Absolute seek for the scrubber; 0 when media is unbounded. */
    fun seekTo(noteId: String, positionMs: Long) {
        val player = players[noteId] ?: return
        val duration = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
        player.seekTo(positionMs.coerceIn(0L, duration))
    }

    fun positionMs(noteId: String): Long = players[noteId]?.currentPosition ?: 0L

    /** Prepared media duration; 0 while unknown/unbounded (live-ish sources). */
    fun durationMs(noteId: String): Long =
        players[noteId]?.duration?.takeIf { it > 0 } ?: 0L

    /** Pause all slots when the hosting lifecycle stops/backgrounds. */
    fun pauseAll() {
        pausedByLifecycle = true
        players.values.forEach { it.playWhenReady = false }
    }

    /** Resume the visible slot when the hosting lifecycle returns to foreground. */
    fun resumeVisible() {
        if (!pausedByLifecycle) return
        pausedByLifecycle = false
        val visibleId = lastVisibleId ?: return
        if (lastAutoplayAllowed) {
            players[visibleId]?.playWhenReady = true
        }
    }

    fun releaseAll() {
        players.values.forEach(ExoPlayer::release)
        players.clear()
        mutablePlayers.value = emptyMap()
        mediaSources.clear()
        failoverSlot = null
        lastVisibleId = null
        pausedByLifecycle = false
    }
}

/**
 * FED-004 candidate chain for one note: the rendition pick first, then
 * mirrors, then every other rendition (tall→short). A pure ordering over
 * shared-core data — no platform state.
 */
internal class MediaSources private constructor(private val candidates: List<String>) {

    private var index = 0

    fun current(): String = candidates[index]

    /** Advance on error; null when the chain is exhausted. */
    fun advance(): String? {
        if (index + 1 >= candidates.size) return null
        index += 1
        return candidates[index]
    }

    companion object {
        fun forNote(
            note: FeedNote,
            quality: space.bitos.core.settings.VideoQualitySetting,
            targetHeight: Int,
        ): MediaSources {
            val video = note.video ?: return MediaSources(listOf(""))
            // Shared pick rule (UX U9): AUTO = tallest fitting the display,
            // HIGH = tallest rung, LOW = data saver (shortest rung ≥360p,
            // else shortest available).
            val pick = when (quality) {
                space.bitos.core.settings.VideoQualitySetting.HIGH -> video.selectTallestRendition()
                space.bitos.core.settings.VideoQualitySetting.LOW -> video.selectDataSaverRendition()
                space.bitos.core.settings.VideoQualitySetting.AUTO -> video.selectRendition(targetHeight)
            }
            val ordered = buildList {
                add(pick)
                video.fallbackUrls.forEach { add(it) }
                video.renditions.forEach { add(it.url) }
            }.distinct()
            // The pick may coincide with the primary; never hand the failed
            // URL back. Keep at least one entry so the slot can prepare.
            val chain = if (ordered.isEmpty()) listOf(video.url) else ordered
            return MediaSources(chain)
        }
    }
}

/** Logical display height used by the shared rendition rule. */
internal fun logicalDisplayHeight(heightPixels: Int, density: Float): Int {
    val safeDensity = density.takeIf { it.isFinite() && it > 0f } ?: 1f
    // Match the Bitz rendition study's 640 logical-pixel quality floor.
    return (heightPixels / safeDensity).roundToInt().coerceAtLeast(640)
}
