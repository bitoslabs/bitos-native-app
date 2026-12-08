package space.bitos.app.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import space.bitos.app.ui.create.meme.MemeRemixSeed
import space.bitos.app.ui.create.meme.MemeSoundSeed

/**
 * Typed full-screen overlay destinations hosted above the top-level tab shell.
 *
 * Replaces the former 12-boolean `if / else if` chain in [BitOSApp] so push,
 * pop, and system Back follow a deterministic LIFO back stack with zero
 * stacked-flag leaks.
 */
sealed interface ShellOverlay {
    /** Whether the bottom tab bar must stay hidden while this overlay is on top. */
    val hidesBottomBar: Boolean get() = false

    data class StaticPage(val page: String) : ShellOverlay {
        override val hidesBottomBar: Boolean = true
    }
    data object Zaps : ShellOverlay {
        override val hidesBottomBar: Boolean = true
    }
    data class CreateNote(val seedTags: List<List<String>> = emptyList()) : ShellOverlay {
        override val hidesBottomBar: Boolean = true
    }
    data object TrendingSounds : ShellOverlay {
        override val hidesBottomBar: Boolean = true
    }
    data object Bookmarks : ShellOverlay {
        override val hidesBottomBar: Boolean = true
    }
    data object CreateHub : ShellOverlay {
        override val hidesBottomBar: Boolean = true
    }
    data class MemeRemix(val seed: MemeRemixSeed) : ShellOverlay {
        override val hidesBottomBar: Boolean = true
    }
    data class MemeSound(val seed: MemeSoundSeed) : ShellOverlay {
        override val hidesBottomBar: Boolean = true
    }
    data object More : ShellOverlay {
        override val hidesBottomBar: Boolean = true
    }
    data class Settings(val section: String? = null) : ShellOverlay {
        override val hidesBottomBar: Boolean = true
    }
    data class AuthorBitz(val authorPubkey: String, val initialNoteId: String) : ShellOverlay {
        override val hidesBottomBar: Boolean = true
    }
    data class AuthorProfile(val pubkey: String) : ShellOverlay
}

/**
 * Deterministic LIFO overlay stack for [BitOSApp].
 */
@Stable
class ShellOverlayStack {
    private val entries = mutableStateListOf<ShellOverlay>()

    val current: ShellOverlay? get() = entries.lastOrNull()
    val isEmpty: Boolean get() = entries.isEmpty()
    val size: Int get() = entries.size
    val hidesBottomBar: Boolean get() = current?.hidesBottomBar == true

    /** Push [overlay] onto the stack, skipping duplicate consecutive entries. */
    fun push(overlay: ShellOverlay) {
        if (entries.lastOrNull() == overlay) return
        entries.add(overlay)
    }

    /** Replace the top overlay (or push if empty) for sibling transitions. */
    fun replaceTop(overlay: ShellOverlay) {
        if (entries.isEmpty()) {
            entries.add(overlay)
        } else {
            entries[entries.lastIndex] = overlay
        }
    }

    /** Pop and return the top overlay, or null when already on tabs. */
    fun pop(): ShellOverlay? =
        if (entries.isEmpty()) null else entries.removeAt(entries.lastIndex)

    /** Whether any entry in the stack is an [ShellOverlay.AuthorProfile]. */
    fun containsAuthorProfile(): Boolean = entries.any { it is ShellOverlay.AuthorProfile }

    /** Clear all overlays, returning directly to the active top-level tab. */
    fun clear() {
        entries.clear()
    }
}
