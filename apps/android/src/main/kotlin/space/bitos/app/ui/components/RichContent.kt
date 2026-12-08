package space.bitos.app.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import space.bitos.app.ui.theme.AppIcons
import space.bitos.app.ui.theme.BitOSColors
import java.net.URL

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import space.bitos.core.nostr.RichToken

/**
 * APP-005 rich content (unified feature spec §3.5): NIP-27 rich body,
 * media tiles with a fullscreen zoomable viewer, and the NIP-36 sensitive
 * cover. Tokens come from the shared `Nip27` tokenizer (single source of
 * truth on both platforms).
 */

/**
 * Bounded LRU cache for NIP-27 tokenization so fast scrolling / LazyColumn
 * item recycling never re-runs the tokenizer on the main thread.
 */
object Nip27TokenCache {
    private const val MAX_ENTRIES = 512
    private val cache = object : LinkedHashMap<String, List<RichToken>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<RichToken>>?): Boolean =
            size > MAX_ENTRIES
    }

    @Synchronized
    fun tokenize(noteId: String, content: String): List<RichToken> {
        val key = "$noteId:${content.length}:${content.hashCode()}"
        cache[key]?.let { return it }
        val tokens = space.bitos.core.nostr.Nip27.tokenize(content)
        cache[key] = tokens
        return tokens
    }

    @Synchronized
    internal fun clear() {
        cache.clear()
    }
}

/**
 * Bounded LRU cache of resolved single-image aspect ratios so scrolled-off
 * cards keep their exact height when recycled instead of flashing 4:3 and
 * jumping the LazyColumn scroll position.
 */
internal object MediaAspectRatioCache {
    private const val MAX_ENTRIES = 512
    private val cache = object : LinkedHashMap<String, Float>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Float>?): Boolean =
            size > MAX_ENTRIES
    }

    @Synchronized
    fun get(url: String): Float? = cache[url]

    @Synchronized
    fun put(url: String, ratio: Float) {
        cache[url] = ratio
    }

    @Synchronized
    fun clear() {
        cache.clear()
    }
}

/** NIP-27 rich body: entities, links and hashtags tappable. */
@Composable
fun RichText(
    tokens: List<RichToken>,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    /** Body color override (video captions render white). */
    color: Color = BitOSColors.textPrimary,
    /** Media link URLs already rendered as tiles — hidden from the body. */
    hiddenMediaUrls: Set<String> = emptySet(),
    /** Mention display-name resolver (profile entities show @name). */
    resolveMentionName: ((String) -> String?)? = null,
    /** Non-profile entity tap (note1/nevent1/naddr1) → open thread. */
    onOpenNoteRef: ((String) -> Unit)? = null,
    /** APP-005 Show more/less: reports whether the body overflowed the
     * [maxLines] clamp (only meaningful with a finite limit). */
    onOverflow: ((Boolean) -> Unit)? = null,
    onOpenProfile: ((String) -> Unit)? = null,
    onOpenHashtag: ((String) -> Unit)? = null,
    /** External-link tap interception (confirm sheet); null = open directly. */
    onOpenExternalLink: ((String) -> Unit)? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val linkColor = BitOSColors.primary
    val linkStyles = remember(linkColor) {
        TextLinkStyles(
            style = SpanStyle(color = linkColor, fontWeight = FontWeight.W500),
        )
    }
    val currentOnExternalLink = androidx.compose.runtime.rememberUpdatedState(onOpenExternalLink)
    val currentOnHashtag = androidx.compose.runtime.rememberUpdatedState(onOpenHashtag)
    val currentOnProfile = androidx.compose.runtime.rememberUpdatedState(onOpenProfile)
    val currentOnNoteRef = androidx.compose.runtime.rememberUpdatedState(onOpenNoteRef)
    // Resolve mention names once into a compact list key so buildAnnotatedString
    // only reruns when a referenced profile actually arrives or changes.
    val resolvedMentions = if (resolveMentionName == null) {
        emptyList()
    } else {
        tokens.mapNotNull { token ->
            if (token is RichToken.Nostr && token.entity == RichToken.Entity.PROFILE) {
                token.hex?.let(resolveMentionName)
            } else {
                null
            }
        }
    }
    val annotated = remember(tokens, hiddenMediaUrls, resolvedMentions, linkStyles) {
        buildAnnotatedString {
            for (token in tokens) {
                when (token) {
                    is RichToken.Text -> append(token.value)
                    is RichToken.Link -> {
                        // Bare media links render as tiles below — the raw URL
                        // disappears from the body (web parity).
                        if (token.url in hiddenMediaUrls) continue
                        withLink(
                            androidx.compose.ui.text.LinkAnnotation.Url(token.url, linkStyles) {
                                val handler = currentOnExternalLink.value
                                if (handler != null) {
                                    handler(token.url)
                                } else {
                                    // External links open the system browser.
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse(token.url),
                                            ),
                                        )
                                    }
                                }
                            },
                        ) { append(token.label ?: token.url) }
                    }
                    is RichToken.Hashtag -> withLink(
                        androidx.compose.ui.text.LinkAnnotation.Clickable(
                            tag = "hashtag:${token.tag}",
                            styles = linkStyles,
                            linkInteractionListener = { currentOnHashtag.value?.invoke(token.tag) },
                        ),
                    ) { append("#${token.tag}") }
                    is RichToken.Nostr -> {
                        // Web parity: profile mentions resolve to @display-name
                        // once metadata lands; note refs stay shortened ids.
                        val display = if (token.entity == RichToken.Entity.PROFILE) {
                            token.hex?.let { hex ->
                                resolveMentionName?.invoke(hex)?.let { "@$it" }
                            } ?: if (token.raw.length > 14) token.raw.take(10) + "…" else token.raw
                        } else {
                            if (token.raw.length > 14) token.raw.take(10) + "…" else token.raw
                        }
                        withLink(
                            androidx.compose.ui.text.LinkAnnotation.Clickable(
                                tag = "nostr:${token.raw}",
                                styles = linkStyles,
                                linkInteractionListener = {
                                    if (token.entity == RichToken.Entity.PROFILE) {
                                        token.hex?.let { hex -> currentOnProfile.value?.invoke(hex) }
                                    } else {
                                        // note1/nevent1/naddr1 → thread (web parity).
                                        currentOnNoteRef.value?.invoke(token.raw)
                                    }
                                },
                            ),
                        ) { append(display) }
                    }
                }
            }
        }
    }
    Text(
        annotated,
        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(color = color),
        modifier = modifier,
        maxLines = maxLines,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        onTextLayout = { result ->
            if (onOverflow != null && maxLines != Int.MAX_VALUE) {
                onOverflow(result.hasVisualOverflow)
            }
        },
    )
}

/** Media tiles (≤9): Facebook-style adaptive collage for 1–5+ items;
 *  bare video links get a play-glyph tile that opens a fullscreen player. */
@Composable
fun MediaRow(urls: List<String>, modifier: Modifier = Modifier, onOpen: (String) -> Unit) {
    val media = remember(urls) { urls.take(9) }
    if (media.isEmpty()) return
    var playUrl by remember { mutableStateOf<String?>(null) }
    val onTileClick: (String) -> Unit = { url ->
        if (isVideoMediaUrl(url)) playUrl = url else onOpen(url)
    }
    val gap = 3.dp
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp)),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        when (media.size) {
            1 -> SingleMediaTile(url = media[0], onClick = { onTileClick(media[0]) })
            2 -> MediaCollageRow(urls = media, aspectRatio = 1f, gap = gap, onTileClick = onTileClick)
            3 -> {
                MediaTile(
                    url = media[0],
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f),
                    onClick = { onTileClick(media[0]) },
                )
                MediaCollageRow(urls = media.subList(1, 3), aspectRatio = 4f / 3f, gap = gap, onTileClick = onTileClick)
            }
            4 -> {
                MediaCollageRow(urls = media.subList(0, 2), aspectRatio = 1f, gap = gap, onTileClick = onTileClick)
                MediaCollageRow(urls = media.subList(2, 4), aspectRatio = 1f, gap = gap, onTileClick = onTileClick)
            }
            else -> {
                MediaCollageRow(urls = media.subList(0, 2), aspectRatio = 4f / 3f, gap = gap, onTileClick = onTileClick)
                MediaCollageRow(
                    urls = media.subList(2, 5),
                    aspectRatio = 1f,
                    gap = gap,
                    overflowCount = (media.size - 5).coerceAtLeast(0),
                    onTileClick = onTileClick,
                )
            }
        }
    }
    playUrl?.let { url ->
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { playUrl = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        ) {
            FullscreenVideoPlayer(url = url, onDismiss = { playUrl = null })
        }
    }
}

@Composable
private fun SingleMediaTile(url: String, onClick: () -> Unit) {
    if (isVideoMediaUrl(url)) {
        MediaTile(
            url = url,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            onClick = onClick,
        )
        return
    }
    // Reuse cached aspect ratio so recycled rows keep their exact height;
    // default to 4:3 only on first decode, then clamp to [0.75, 1.91].
    var aspectRatio by remember(url) {
        mutableStateOf(MediaAspectRatioCache.get(url) ?: (4f / 3f))
    }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .background(BitOSColors.surfaceElevated)
            .clickable(onClickLabel = "Open media", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        coil.compose.AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            onSuccess = { state ->
                val d = state.result.drawable
                if (d.intrinsicWidth > 0 && d.intrinsicHeight > 0) {
                    val natural = (d.intrinsicWidth.toFloat() / d.intrinsicHeight.toFloat()).coerceIn(0.75f, 1.91f)
                    MediaAspectRatioCache.put(url, natural)
                    if (kotlin.math.abs(natural - aspectRatio) > 0.01f) {
                        aspectRatio = natural
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun MediaCollageRow(
    urls: List<String>,
    aspectRatio: Float,
    gap: androidx.compose.ui.unit.Dp,
    overflowCount: Int = 0,
    onTileClick: (String) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        urls.forEachIndexed { index, url ->
            val badge = if (overflowCount > 0 && index == urls.lastIndex) overflowCount else 0
            MediaTile(
                url = url,
                modifier = Modifier.weight(1f).aspectRatio(aspectRatio),
                overflowCount = badge,
                onClick = { onTileClick(url) },
            )
        }
    }
}

@Composable
private fun MediaTile(
    url: String,
    modifier: Modifier = Modifier,
    overflowCount: Int = 0,
    onClick: () -> Unit,
) {
    val isVideo = isVideoMediaUrl(url)
    Box(
        modifier.clickable(onClickLabel = if (isVideo) "Play video" else "Open media", onClick = onClick),
    ) {
        if (isVideo) {
            Box(Modifier.fillMaxSize().background(BitOSColors.surfaceElevated), contentAlignment = Alignment.Center) {
                Icon(
                    AppIcons.Play,
                    contentDescription = null,
                    tint = BitOSColors.textSecondary,
                    modifier = Modifier.size(32.dp),
                )
            }
        } else {
            RemoteBitmapImage(url = url, contentScale = ContentScale.Crop)
        }
        if (overflowCount > 0) {
            Box(
                Modifier.fillMaxSize().background(Color(0x88000000)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "+$overflowCount",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

// Canonical video-link test lives in AttachmentPreviewRow.kt (same
// package); RichContent's former private copy was removed to keep one
// helper.

/**
 * imeta video preview tile (comment-sheet origin cards): poster art (or an
 * elevated tile) with a play glyph; tap opens the fullscreen player. The
 * URL lives on `FeedNote.video`, not in content links, so [MediaRow] never
 * sees it — without this tile a Bitz origin card renders an empty body.
 */
@Composable
fun VideoPreviewTile(
    url: String,
    posterUrl: String?,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 9f / 16f,
) {
    var play by remember { mutableStateOf(false) }
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(12.dp))
            .background(BitOSColors.surfaceElevated)
            .clickable(onClickLabel = "Play video") { play = true },
        contentAlignment = Alignment.Center,
    ) {
        posterUrl?.let { poster ->
            coil.compose.AsyncImage(
                model = poster,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .size(52.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Color(0x99000000)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(AppIcons.Play, contentDescription = "Play video", tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
    if (play) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { play = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        ) {
            FullscreenVideoPlayer(url = url, onDismiss = { play = false })
        }
    }
}

/** Single-file fullscreen player for bare video links (released on close). */
@Composable
fun FullscreenVideoPlayer(url: String, onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val player = androidx.compose.runtime.remember(url) {
        androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply {
            setMediaItem(androidx.media3.common.MediaItem.fromUri(url))
            repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
            playWhenReady = true
            prepare()
        }
    }
    androidx.compose.runtime.DisposableEffect(url) {
        onDispose { player.release() }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { ctx ->
                space.bitos.app.player.createTexturePlayerView(
                    context = ctx,
                    useController = true,
                )
            },
            update = { if (it.player !== player) it.player = player },
            onRelease = { it.player = null },
            modifier = Modifier.fillMaxSize(),
        )
        IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopStart).padding(8.dp)) {
            Icon(AppIcons.Close, contentDescription = "Close video", tint = Color.White)
        }
    }
}

/**
 * Remote image tile rendered through the shared Coil loader — the app-wide
 * `ImageLoader` registers the platform GIF decoder, so animated `.gif`
 * attachments play inline (comment sheets, feed tiles, lightbox) instead
 * of decoding a static first frame. The gradient shows until the load
 * lands.
 */
@Composable
fun RemoteBitmapImage(
    url: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    Box(
        modifier
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(BitOSColors.surface, BitOSColors.surfaceElevated),
                ),
            ),
    ) {
        coil.compose.AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

suspend fun loadBitmap(url: String): Bitmap? = withContext(Dispatchers.IO) {
    runCatching { BitmapFactory.decodeStream(URL(url).openStream()) }.getOrNull()
}

/**
 * Local content-Uri thumbnail (composer picks): bounds-first decode with
 * sampling so a 48 MP photo never lands in memory at full resolution —
 * tile-sized is all the composer grid ever shows.
 */
@Composable
fun LocalUriImage(uri: android.net.Uri, resolver: android.content.ContentResolver, modifier: Modifier = Modifier) {
    val bitmap by produceState<Bitmap?>(initialValue = null, uri) {
        value = loadUriThumbnail(resolver, uri)
    }
    Box(
        modifier.background(
            androidx.compose.ui.graphics.Brush.linearGradient(
                listOf(BitOSColors.surface, BitOSColors.surfaceElevated),
            ),
        ),
    ) {
        bitmap?.let { image ->
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

suspend fun loadUriThumbnail(resolver: android.content.ContentResolver, uri: android.net.Uri, maxDim: Int = 512): Bitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxDim && bounds.outHeight / (sample * 2) >= maxDim) sample *= 2
            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        }.getOrNull()
    }

/** Fullscreen zoomable media viewer (lightbox).
 *
 * The original image is always fitted inside the viewport; it is never
 * cropped. Multi-image notes retain their order so the reader can move
 * between attachments without dismissing and reopening the viewer.
 */
@Composable
fun MediaLightbox(
    urls: List<String>,
    initialUrl: String,
    onDismiss: () -> Unit,
) {
    val media = remember(urls) { urls.distinct() }
    val initialPage = remember(media, initialUrl) {
        media.indexOf(initialUrl).coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { media.size })
    val scope = rememberCoroutineScope()
    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0F)),
        contentAlignment = Alignment.Center,
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = scale == 1f,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val pageUrl = media[page]
            RemoteBitmapImage(
                url = pageUrl,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(pageUrl) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.5f
                                }
                            },
                        )
                    }
                    .pointerInput(pageUrl) {
                        awaitEachGesture {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount == 0) break
                                // Let HorizontalPager handle 1-finger swipes when unzoomed.
                                if (pressedCount > 1 || scale > 1f) {
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    val nextScale = (scale * zoom).coerceIn(1f, 5f)
                                    scale = nextScale
                                    if (nextScale > 1f) {
                                        offsetX += pan.x
                                        offsetY += pan.y
                                    } else {
                                        offsetX = 0f
                                        offsetY = 0f
                                    }
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    }
                    .graphicsLayer(
                        scaleX = if (page == pagerState.currentPage) scale else 1f,
                        scaleY = if (page == pagerState.currentPage) scale else 1f,
                        translationX = if (page == pagerState.currentPage) offsetX else 0f,
                        translationY = if (page == pagerState.currentPage) offsetY else 0f,
                        transformOrigin = TransformOrigin.Center,
                    ),
                contentScale = ContentScale.Fit,
            )
        }
        if (media.size > 1) {
            IconButton(
                onClick = {
                    scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
                },
                enabled = pagerState.currentPage > 0,
                modifier = Modifier.align(Alignment.CenterStart).padding(8.dp).size(48.dp),
            ) {
                Icon(AppIcons.ChevronLeft, contentDescription = "Previous image", tint = Color.White)
            }
            IconButton(
                onClick = {
                    scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(media.lastIndex)) }
                },
                enabled = pagerState.currentPage < media.lastIndex,
                modifier = Modifier.align(Alignment.CenterEnd).padding(8.dp).size(48.dp),
            ) {
                Icon(AppIcons.ChevronRight, contentDescription = "Next image", tint = Color.White)
            }
            Text(
                text = "${pagerState.currentPage + 1} of ${media.size}",
                color = Color.White,
                style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x80000000))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0x80000000))
                .clickable(onClickLabel = "Close media") { onDismiss() }
                .padding(10.dp)
                .semantics { contentDescription = "Close media" },
        ) {
            Icon(AppIcons.Close, contentDescription = null, tint = Color.White, modifier = Modifier.height(16.dp))
        }
    }
}

/** Compatibility entry point for single-image surfaces. */
@Composable
fun MediaLightbox(url: String, onDismiss: () -> Unit) =
    MediaLightbox(urls = listOf(url), initialUrl = url, onDismiss = onDismiss)

/** NIP-36 sensitive cover with per-session reveal. */
@Composable
fun SensitiveCover(onReveal: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(BitOSColors.surfaceElevated)
            .semantics { contentDescription = "Sensitive content hidden. Show button." },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = BitOSColors.textTertiary, modifier = Modifier.height(28.dp))
        Text(
            "Sensitive content",
            fontSize = 14.sp,
            fontWeight = FontWeight.W600,
            color = BitOSColors.textSecondary,
            modifier = Modifier.padding(top = 8.dp),
        )
        OutlinedButton(onClick = onReveal, modifier = Modifier.padding(top = 8.dp)) { Text("Show") }
    }
}
