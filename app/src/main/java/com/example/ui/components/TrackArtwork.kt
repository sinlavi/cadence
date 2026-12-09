package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import com.example.data.db.PlaylistCoverTuple
import com.example.ui.icons.AppIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.key.Keyer
import coil.request.ImageRequest
import coil.request.Options
import coil.size.Precision
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.core.model.ArtistArtworkStyle
import com.example.core.util.TextNormalizer
import com.example.data.db.DEMO_URI_PREFIX
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.contrastOnColor
import com.kyant.taglib.TagLib
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.sin

data class ArtistArtworkPrefs(
    val style: ArtistArtworkStyle = ArtistArtworkStyle.TOP_ALBUM,
    val overrides: Map<String, String> = emptyMap()
)

val LocalArtistArtworkPrefs = staticCompositionLocalOf { ArtistArtworkPrefs() }

enum class ArtworkKind {
    TRACK,
    ALBUM,
    ARTIST,
    PLAYLIST,
    FOLDER,
    MIX
}

private data class PlaceholderStyle(
    val bgDark: Color,
    val fgDark: Color,
    val bgLight: Color,
    val fgLight: Color
)

private val SolidPlaceholderSwatches = listOf(
    PlaceholderStyle(Color(0xFF22304D), Color(0xFF8FB3FF), Color(0xFFDEE7FA), Color(0xFF28488E)),
    PlaceholderStyle(Color(0xFF1D3A3A), Color(0xFF6FE3D8), Color(0xFFD7F3EF), Color(0xFF0F6B64)),
    PlaceholderStyle(Color(0xFF3E2942), Color(0xFFE8A4F2), Color(0xFFF3DEF7), Color(0xFF7B2E8A)),
    PlaceholderStyle(Color(0xFF3E2E1E), Color(0xFFF6BE70), Color(0xFFFAECD8), Color(0xFF8C5312)),
    PlaceholderStyle(Color(0xFF263B2D), Color(0xFF8AE0A4), Color(0xFFDCF4E3), Color(0xFF1E6E3B)),
    PlaceholderStyle(Color(0xFF42252A), Color(0xFFF59AA7), Color(0xFFFBE0E4), Color(0xFF91273A)),
    PlaceholderStyle(Color(0xFF2B2D4A), Color(0xFFAAB2FF), Color(0xFFE3E6FA), Color(0xFF3B4399)),
    PlaceholderStyle(Color(0xFF1E3746), Color(0xFF78D0F7), Color(0xFFD9F0FB), Color(0xFF15638A))
)

object ArtworkBitmapMemoryCache {
    private val maxCacheKb: Int = run {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt().coerceAtLeast(16_384)
        (maxKb / 10).coerceIn(4_096, 16_384)
    }

    private val cache = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        val kb = bitmap.allocationByteCount / 1024
        if (kb > maxCacheKb / 2) return
        if (cache.get(key) == null) cache.put(key, bitmap)
    }

    fun remove(key: String) {
        cache.remove(key)
    }

    fun trimToHalf() {
        cache.trimToSize(maxCacheKb / 2)
    }

    fun clear() {
        cache.evictAll()
    }
}

object NoEmbeddedArtUriCache {
    private val negativeHits = object : LruCache<String, Boolean>(1024) {}

    fun hasKnownMissing(contentUri: String?): Boolean {
        if (contentUri.isNullOrBlank()) return false
        return negativeHits.get(contentUri) == true
    }

    fun markMissing(contentUri: String?) {
        if (!contentUri.isNullOrBlank()) {
            negativeHits.put(contentUri, true)
        }
    }

    fun clear(contentUri: String?) {
        if (!contentUri.isNullOrBlank()) {
            negativeHits.remove(contentUri)
        }
    }

    fun clearAll() {
        negativeHits.evictAll()
    }
}

object FailedArtworkUriCache {
    private val failedUris = object : LruCache<String, Boolean>(1024) {}

    fun hasFailed(artworkUri: String?): Boolean {
        if (artworkUri.isNullOrBlank()) return false
        return failedUris.get(artworkUri) == true
    }

    fun markFailed(artworkUri: String?) {
        if (!artworkUri.isNullOrBlank()) {
            failedUris.put(artworkUri, true)
        }
    }

    fun clear(artworkUri: String?) {
        if (!artworkUri.isNullOrBlank()) {
            failedUris.remove(artworkUri)
        }
    }

    fun clearAll() {
        failedUris.evictAll()
    }
}

object ArtworkRevisionRegistry {
    private val counter = AtomicLong(0L)
    private val _globalRevision = MutableStateFlow(0L)
    val globalRevision: StateFlow<Long> = _globalRevision.asStateFlow()
    private val uriRevisions = ConcurrentHashMap<String, Long>()
    private val snapshotRevisions = mutableStateMapOf<String, Long>()
    private var hasAnyBumps by mutableStateOf(false)
    private val snapshotLock = Any()

    fun revisionFor(contentUri: String?, artworkUri: String?): Long {
        if (!hasAnyBumps && uriRevisions.isEmpty()) return 0L
        var rev = 0L
        if (!contentUri.isNullOrBlank()) {
            val cRev = snapshotRevisions[contentUri] ?: uriRevisions[contentUri] ?: 0L
            rev = rev xor (cRev * 31L)
        }
        if (!artworkUri.isNullOrBlank()) {
            val aRev = snapshotRevisions[artworkUri] ?: uriRevisions[artworkUri] ?: 0L
            rev = rev xor (aRev * 131L)
        }
        return rev
    }

    fun bump(contentUri: String?, artworkUri: String?) {
        val nextContent = if (!contentUri.isNullOrBlank()) {
            uriRevisions.compute(contentUri) { _, prev -> (prev ?: 0L) + 1L }
        } else null
        val nextArtwork = if (!artworkUri.isNullOrBlank()) {
            uriRevisions.compute(artworkUri) { _, prev -> (prev ?: 0L) + 1L }
        } else null
        if (nextContent != null || nextArtwork != null) {
            synchronized(snapshotLock) {
                Snapshot.withMutableSnapshot {
                    hasAnyBumps = true
                    if (contentUri != null && nextContent != null) {
                        snapshotRevisions[contentUri] = nextContent
                    }
                    if (artworkUri != null && nextArtwork != null) {
                        snapshotRevisions[artworkUri] = nextArtwork
                    }
                }
            }
        }
        _globalRevision.value = counter.incrementAndGet()
    }
}

@Composable
fun SolidCoverPlaceholder(
    seedKey: String,
    modifier: Modifier = Modifier,
    kind: ArtworkKind = ArtworkKind.TRACK,
    shape: Shape = RoundedCornerShape(8.dp),
    iconSize: Dp? = null,
    contentDescription: String? = null
) {
    val ext = LocalCadenceTheme.current
    val swatch = remember(seedKey) {
        val idx = abs(seedKey.hashCode()) % SolidPlaceholderSwatches.size
        SolidPlaceholderSwatches[idx]
    }
    val bgColor = if (ext.isDark) swatch.bgDark else swatch.bgLight
    val fgColor = if (ext.isDark) swatch.fgDark else swatch.fgLight

    val icon: ImageVector = when (kind) {
        ArtworkKind.TRACK -> AppIcons.MusicNote
        ArtworkKind.ALBUM -> AppIcons.Album
        ArtworkKind.ARTIST -> AppIcons.Person
        ArtworkKind.PLAYLIST -> AppIcons.LibraryMusic
        ArtworkKind.FOLDER -> AppIcons.Folder
        ArtworkKind.MIX -> AppIcons.GraphicEq
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = fgColor,
            modifier = if (iconSize != null) Modifier.size(iconSize) else Modifier.fillMaxSize(0.46f)
        )
    }
}

@Composable
fun TrackArtwork(
    artworkUri: String?,
    contentUri: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    isCircular: Boolean = false,
    highRes: Boolean = false,
    shape: Shape? = null,
    placeholderKind: ArtworkKind = if (isCircular) ArtworkKind.ARTIST else ArtworkKind.TRACK,
    placeholderSeed: String? = null,
    placeholderIconSize: Dp? = null,
    useEmbeddedFallback: Boolean = true,
    contentScale: ContentScale = ContentScale.Crop,
    maxDecodeSizePx: Int = 0
) {
    val context = LocalContext.current
    val ext = LocalCadenceTheme.current
    val effectiveShape = shape ?: if (isCircular) CircleShape else RoundedCornerShape(cornerRadius)
    val seed = placeholderSeed ?: contentDescription ?: artworkUri ?: contentUri ?: "Cadence"
    val effectiveHighRes = highRes
    val artRevision = ArtworkRevisionRegistry.revisionFor(contentUri, artworkUri)
    val resolvedDecodePx = remember(maxDecodeSizePx, effectiveHighRes, ext.isLiteSpeed) {
        when {
            maxDecodeSizePx > 0 -> maxDecodeSizePx
            effectiveHighRes -> if (ext.isLiteSpeed) 960 else 1440
            ext.isLiteSpeed -> 160
            else -> 240
        }
    }

    val primaryModel: Any? = remember(artworkUri) {
        when {
            artworkUri.isNullOrBlank() -> null
            artworkUri.startsWith("/") -> File(artworkUri)
            artworkUri.startsWith("file://") -> artworkUri.toUri()
            else -> artworkUri
        }
    }
    var primaryFailed by remember(artworkUri, artRevision) {
        mutableStateOf(primaryModel == null || FailedArtworkUriCache.hasFailed(artworkUri))
    }
    var embeddedFailed by remember(contentUri, primaryFailed, artRevision) {
        mutableStateOf(NoEmbeddedArtUriCache.hasKnownMissing(contentUri))
    }

    val isDemoUri = contentUri?.startsWith(DEMO_URI_PREFIX) == true

    // Android's MediaStore albumart content provider often returns blurry low-res thumbnails (256-512px).
    // For full-res surfaces, extract embedded audio artwork first when available and fall back to MediaStore URI.
    val preferEmbeddedForHighRes = effectiveHighRes &&
        useEmbeddedFallback &&
        !isDemoUri &&
        !contentUri.isNullOrBlank() &&
        !embeddedFailed &&
        artworkUri?.startsWith("content://media/") == true

    val activeModel: Any? = remember(
        primaryModel,
        primaryFailed,
        contentUri,
        useEmbeddedFallback,
        effectiveHighRes,
        embeddedFailed,
        artRevision,
        preferEmbeddedForHighRes,
        isDemoUri
    ) {
        when {
            preferEmbeddedForHighRes -> {
                EmbeddedAudioArtworkModel(contentUri = contentUri, highRes = true, revision = artRevision)
            }
            primaryModel != null && !primaryFailed -> primaryModel
            useEmbeddedFallback && !isDemoUri && !contentUri.isNullOrBlank() && !embeddedFailed -> {
                EmbeddedAudioArtworkModel(contentUri = contentUri, highRes = effectiveHighRes, revision = artRevision)
            }
            else -> null
        }
    }
    val activeIsEmbedded = activeModel is EmbeddedAudioArtworkModel
    val imageRequest = remember(context, activeModel, effectiveHighRes, ext.isLiteSpeed, artRevision, artworkUri, resolvedDecodePx) {
        activeModel?.let { model ->
            ImageRequest.Builder(context)
                .data(model)
                .size(resolvedDecodePx)
                .precision(if (effectiveHighRes) Precision.AUTOMATIC else Precision.INEXACT)
                .apply {
                    if (model !is EmbeddedAudioArtworkModel && !artworkUri.isNullOrBlank()) {
                        if (effectiveHighRes) {
                            memoryCacheKey("${artworkUri}#hi#rev$artRevision")
                            if (artRevision > 0L) {
                                diskCacheKey("${artworkUri}#rev$artRevision")
                            }
                        } else if (artRevision > 0L) {
                            memoryCacheKey("${artworkUri}#rev$artRevision")
                            diskCacheKey("${artworkUri}#rev$artRevision")
                        }
                    }
                    if (effectiveHighRes) {
                        allowRgb565(false)
                        bitmapConfig(Bitmap.Config.ARGB_8888)
                    } else {
                        allowRgb565(true)
                    }
                }
                .build()
        }
    }

    Box(
        modifier = modifier.clip(effectiveShape),
        contentAlignment = Alignment.Center
    ) {
        if (imageRequest != null) {
            AsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = contentScale,
                onError = {
                    if (activeIsEmbedded) {
                        NoEmbeddedArtUriCache.markMissing(contentUri)
                        embeddedFailed = true
                    } else {
                        FailedArtworkUriCache.markFailed(artworkUri)
                        primaryFailed = true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            SolidCoverPlaceholder(
                seedKey = seed,
                kind = placeholderKind,
                shape = effectiveShape,
                iconSize = placeholderIconSize,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun PlaylistCollageArtwork(
    items: List<PlaylistCoverTuple>,
    playlistName: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    highRes: Boolean = false,
    contentDescription: String? = playlistName
) {
    val ext = LocalCadenceTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    val topFour = remember(items) { items.take(4) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(ext.tonalSurface),
        contentAlignment = Alignment.Center
    ) {
        when {
            topFour.isEmpty() -> {
                SolidCoverPlaceholder(
                    seedKey = playlistName,
                    kind = ArtworkKind.PLAYLIST,
                    shape = shape,
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize()
                )
            }
            topFour.size == 1 -> {
                val item = topFour[0]
                TrackArtwork(
                    artworkUri = item.artworkUri,
                    contentUri = item.contentUri,
                    contentDescription = contentDescription,
                    highRes = highRes,
                    shape = shape,
                    placeholderKind = ArtworkKind.PLAYLIST,
                    placeholderSeed = item.title,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                val gapColor = ext.dividerColor
                val tl = topFour.getOrNull(0)
                val tr = topFour.getOrNull(1)
                val bl = topFour.getOrNull(2)
                val br = topFour.getOrNull(3)
                val cellDecodePx = when {
                    highRes && ext.isLiteSpeed -> 192
                    highRes -> 320
                    ext.isLiteSpeed -> 96
                    else -> 144
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            drawContent()
                            val strokePx = 1.dp.toPx()
                            val midX = size.width * 0.5f
                            val midY = size.height * 0.5f
                            drawLine(
                                color = gapColor,
                                start = Offset(midX, 0f),
                                end = Offset(midX, size.height),
                                strokeWidth = strokePx
                            )
                            drawLine(
                                color = gapColor,
                                start = Offset(0f, midY),
                                end = Offset(size.width, midY),
                                strokeWidth = strokePx
                            )
                        }
                ) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        CollageTileCell(
                            item = tl,
                            fallbackSeed = "${playlistName}_0",
                            maxDecodeSizePx = cellDecodePx,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        CollageTileCell(
                            item = tr,
                            fallbackSeed = "${playlistName}_1",
                            maxDecodeSizePx = cellDecodePx,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        CollageTileCell(
                            item = bl,
                            fallbackSeed = "${playlistName}_2",
                            maxDecodeSizePx = cellDecodePx,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        CollageTileCell(
                            item = br,
                            fallbackSeed = "${playlistName}_3",
                            maxDecodeSizePx = cellDecodePx,
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollageTileCell(
    item: PlaylistCoverTuple?,
    fallbackSeed: String,
    maxDecodeSizePx: Int,
    modifier: Modifier = Modifier
) {
    if (item != null) {
        TrackArtwork(
            artworkUri = item.artworkUri,
            contentUri = item.contentUri,
            contentDescription = null,
            cornerRadius = 0.dp,
            shape = RoundedCornerShape(0.dp),
            placeholderKind = ArtworkKind.TRACK,
            placeholderSeed = item.title,
            maxDecodeSizePx = maxDecodeSizePx,
            modifier = modifier
        )
    } else {
        SolidCoverPlaceholder(
            seedKey = fallbackSeed,
            kind = ArtworkKind.PLAYLIST,
            shape = RoundedCornerShape(0.dp),
            contentDescription = null,
            modifier = modifier
        )
    }
}

@Composable
fun ArtistAvatar(
    artistName: String,
    artworkUri: String?,
    fallbackContentUri: String?,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val artistPrefs = LocalArtistArtworkPrefs.current
    val normKey = remember(artistName) { TextNormalizer.normalizeForSearch(artistName) }
    val overrideUri = artistPrefs.overrides[normKey]?.takeIf { it.isNotBlank() }
    val effectiveArtworkUri = overrideUri ?: artworkUri
    val hasAlbumOrOverrideArt = overrideUri != null ||
        !artworkUri.isNullOrBlank() ||
        !fallbackContentUri.isNullOrBlank()
    val swatch = remember(artistName) {
        SolidPlaceholderSwatches[abs(artistName.hashCode()) % SolidPlaceholderSwatches.size]
    }
    val initial = remember(artistName) {
        artistName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when {
            overrideUri != null || (artistPrefs.style == ArtistArtworkStyle.TOP_ALBUM && hasAlbumOrOverrideArt) -> {
                TrackArtwork(
                    artworkUri = effectiveArtworkUri,
                    contentUri = fallbackContentUri,
                    contentDescription = artistName,
                    isCircular = true,
                    placeholderKind = ArtworkKind.ARTIST,
                    placeholderSeed = artistName,
                    useEmbeddedFallback = !fallbackContentUri.isNullOrBlank(),
                    modifier = Modifier.fillMaxSize()
                )
            }
            artistPrefs.style == ArtistArtworkStyle.ICON -> {
                SolidCoverPlaceholder(
                    seedKey = artistName,
                    kind = ArtworkKind.ARTIST,
                    shape = CircleShape,
                    contentDescription = artistName,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                val avatarBg = if (ext.isDark) swatch.bgDark else swatch.bgLight
                val preferredFg = if (ext.isDark) swatch.fgDark else swatch.fgLight
                val safeFg = remember(avatarBg, preferredFg) {
                    if (ColorUtils.calculateContrast(preferredFg.toArgb(), avatarBg.toArgb()) >= 4.5) {
                        preferredFg
                    } else {
                        contrastOnColor(avatarBg)
                    }
                }
                Surface(
                    color = avatarBg,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxSize()
                ) {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val minSide = minOf(maxWidth, maxHeight)
                        val density = LocalDensity.current
                        val dynamicFontSize = remember(minSide, density) {
                            val spVal = with(density) { (minSide * 0.50f).toSp() }
                            if (spVal.value < 11f) 11.sp else spVal
                        }
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.h6.copy(
                                fontSize = dynamicFontSize,
                                lineHeight = dynamicFontSize,
                                fontWeight = FontWeight.Bold
                            ),
                            color = safeFg,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

data class EmbeddedAudioArtworkModel(
    val contentUri: String,
    val highRes: Boolean = false,
    val revision: Long = 0L
)

class EmbeddedAudioArtworkKeyer : Keyer<EmbeddedAudioArtworkModel> {
    override fun key(data: EmbeddedAudioArtworkModel, options: Options): String {
        return "embedded_art:${data.contentUri}#${data.highRes}#${data.revision}"
    }
}

class EmbeddedAudioArtworkFetcher(
    private val context: Context,
    private val model: EmbeddedAudioArtworkModel,
    private val options: Options
) : Fetcher {
    override suspend fun fetch(): FetchResult? = withContext(Dispatchers.IO) {
        if (NoEmbeddedArtUriCache.hasKnownMissing(model.contentUri)) return@withContext null
        val bytes = extractEmbeddedPictureBytesShared(context, model.contentUri)
        if (bytes == null) {
            NoEmbeddedArtUriCache.markMissing(model.contentUri)
            return@withContext null
        }
        val isLegacyOrLowRam = AdaptivePerformanceMonitor.shouldUseLowMemoryArtwork(context)
        val sampleSize = if (model.highRes) 1 else 2
        val maxDim = when {
            model.highRes && isLegacyOrLowRam -> 960
            model.highRes -> 1440
            isLegacyOrLowRam -> 128
            else -> 224
        }
        val bmp = decodeBoundedBitmap(
            bytes = bytes,
            maxDimPx = maxDim,
            minSample = sampleSize,
            preferRgb565 = !model.highRes
        ) ?: return@withContext null
        DrawableResult(
            drawable = BitmapDrawable(options.context.resources, bmp),
            isSampled = !model.highRes,
            dataSource = DataSource.DISK
        )
    }

    class Factory(private val context: Context) : Fetcher.Factory<EmbeddedAudioArtworkModel> {
        override fun create(
            data: EmbeddedAudioArtworkModel,
            options: Options,
            imageLoader: ImageLoader
        ): Fetcher = EmbeddedAudioArtworkFetcher(context.applicationContext, data, options)
    }
}

suspend fun loadTrackArtworkBitmap(
    context: Context,
    artworkUri: String?,
    contentUri: String?,
    maxDimPx: Int = 256,
    preferRgb565: Boolean = AdaptivePerformanceMonitor.shouldUseLowMemoryArtwork(context)
): Bitmap? = withContext(Dispatchers.IO) {
    if (!artworkUri.isNullOrBlank()) {
        runCatching {
            val uri = Uri.parse(artworkUri)
            val localPath = when {
                artworkUri.startsWith("/") -> artworkUri
                uri.scheme == "file" -> uri.path
                else -> null
            }
            if (localPath != null) {
                val file = File(localPath)
                if (file.exists()) {
                    decodeBoundedFileBitmap(localPath, maxDimPx = maxDimPx, preferRgb565 = preferRgb565)?.let { return@withContext it }
                }
            } else {
                decodeBoundedUriBitmap(context, uri, maxDimPx = maxDimPx, preferRgb565 = preferRgb565)?.let { return@withContext it }
            }
        }
    }
    if (!contentUri.isNullOrBlank() && !NoEmbeddedArtUriCache.hasKnownMissing(contentUri)) {
        val bytes = extractEmbeddedPictureBytesShared(context, contentUri)
        if (bytes != null) {
            decodeBoundedBitmap(bytes, maxDimPx = maxDimPx, preferRgb565 = preferRgb565)?.let { return@withContext it }
        } else {
            NoEmbeddedArtUriCache.markMissing(contentUri)
        }
    }
    null
}

private fun decodeBoundedFileBitmap(
    path: String,
    maxDimPx: Int,
    preferRgb565: Boolean = false
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    if (maxDimPx > 0) {
        while ((bounds.outWidth / sample) > maxDimPx * 2 || (bounds.outHeight / sample) > maxDimPx * 2) {
            sample *= 2
        }
    }
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeFile(path, opts)
}

private fun decodeBoundedUriBitmap(
    context: Context,
    uri: Uri,
    maxDimPx: Int,
    preferRgb565: Boolean = false
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
    } ?: return null
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    if (maxDimPx > 0) {
        while ((bounds.outWidth / sample) > maxDimPx * 2 || (bounds.outHeight / sample) > maxDimPx * 2) {
            sample *= 2
        }
    }
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
    }
    return context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, opts)
    }
}

private val inFlightEmbeddedExtractions = ConcurrentHashMap<String, CompletableDeferred<ByteArray?>>()
private val liteEmbeddedExtractSemaphore = Semaphore(2)
private val standardEmbeddedExtractSemaphore = Semaphore(4)

private suspend fun extractEmbeddedPictureBytesShared(context: Context, contentUri: String): ByteArray? {
    inFlightEmbeddedExtractions[contentUri]?.let { return it.await() }
    val deferred = CompletableDeferred<ByteArray?>()
    val racer = inFlightEmbeddedExtractions.putIfAbsent(contentUri, deferred)
    if (racer != null) return racer.await()
    val semaphore = if (AdaptivePerformanceMonitor.shouldUseLowMemoryArtwork(context)) {
        liteEmbeddedExtractSemaphore
    } else {
        standardEmbeddedExtractSemaphore
    }
    return try {
        val bytes = semaphore.withPermit {
            withContext(NonCancellable) {
                extractEmbeddedPictureBytes(context, contentUri)
            }
        }
        deferred.complete(bytes)
        bytes
    } catch (t: Throwable) {
        deferred.complete(null)
        throw t
    } finally {
        inFlightEmbeddedExtractions.remove(contentUri, deferred)
    }
}

fun findCachedTrackArtworkBitmap(contentUri: String?): Bitmap? {
    if (contentUri.isNullOrBlank()) return null
    return ArtworkBitmapMemoryCache.get("${contentUri}#hi") ?: ArtworkBitmapMemoryCache.get(contentUri)
}

fun extractEmbeddedPictureBytesSync(context: Context, contentUri: String): ByteArray? =
    extractEmbeddedPictureBytes(context, contentUri)

private fun extractEmbeddedPictureBytes(context: Context, contentUri: String): ByteArray? {
    if (contentUri.startsWith(DEMO_URI_PREFIX)) return null
    val uri = Uri.parse(contentUri)
    val isLocalPath = uri.scheme == "file" || contentUri.startsWith("/")
    // TagLib C++ header parse avoids Binder/MediaExtractor IPC overhead for embedded APIC/covr tags.
    val tagLibBytes = runCatching {
        val pfd = if (isLocalPath) {
            val f = File(uri.path ?: contentUri)
            if (f.exists()) android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY) else null
        } else {
            context.contentResolver.openFileDescriptor(uri, "r")
        }
        pfd?.use { fd ->
            val pics = TagLib.getMetadata(fd.dup().detachFd(), true)?.pictures ?: emptyArray()
            val front = pics.firstOrNull { it.pictureType.equals("Front Cover", ignoreCase = true) && it.data.isNotEmpty() }
                ?: pics.firstOrNull { it.data.isNotEmpty() }
            front?.data
        }
    }.getOrNull()
    if (tagLibBytes != null && tagLibBytes.isNotEmpty()) return tagLibBytes

    return runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            if (isLocalPath) {
                retriever.setDataSource(uri.path ?: contentUri)
            } else {
                retriever.setDataSource(context, uri)
            }
            retriever.embeddedPicture
        } finally {
            runCatching { retriever.release() }
        }
    }.getOrNull()?.takeIf { it.isNotEmpty() }
}

private fun decodeBoundedBitmap(
    bytes: ByteArray,
    maxDimPx: Int,
    minSample: Int = 1,
    preferRgb565: Boolean = false
): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = minSample.coerceAtLeast(1)
    if (bounds.outWidth > 0 && bounds.outHeight > 0 && maxDimPx > 0) {
        while ((bounds.outWidth / sample) > maxDimPx * 2 || (bounds.outHeight / sample) > maxDimPx * 2) {
            sample *= 2
        }
    }
    val opts = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
}

@OptIn(coil.annotation.ExperimentalCoilApi::class)
fun invalidateTrackArtworkCache(
    context: Context,
    contentUri: String?,
    artworkUri: String?
) {
    ArtworkRevisionRegistry.bump(contentUri, artworkUri)
    if (!contentUri.isNullOrBlank()) {
        NoEmbeddedArtUriCache.clear(contentUri)
        ArtworkBitmapMemoryCache.remove(contentUri)
        ArtworkBitmapMemoryCache.remove("${contentUri}#hi")
        runCatching {
            val loader = coil.Coil.imageLoader(context)
            val embeddedPrefix = "embedded_art:${contentUri}#"
            loader.memoryCache?.let { mem ->
                val matchingKeys = mem.keys.filter { it.key.startsWith(embeddedPrefix) }
                matchingKeys.forEach { mem.remove(it) }
            }
            loader.diskCache?.remove("embedded_art:${contentUri}#false#0")
            loader.diskCache?.remove("embedded_art:${contentUri}#true#0")
        }
    }
    if (!artworkUri.isNullOrBlank()) {
        FailedArtworkUriCache.clear(artworkUri)
        runCatching {
            val loader = coil.Coil.imageLoader(context)
            loader.memoryCache?.let { mem ->
                val matchingKeys = mem.keys.filter { it.key == artworkUri || it.key.startsWith("${artworkUri}#") }
                matchingKeys.forEach { mem.remove(it) }
            }
            loader.diskCache?.remove(artworkUri)
        }
    }
}

suspend fun loadOriginalArtworkBytes(
    context: Context,
    artworkUri: String?,
    contentUri: String?
): Pair<ByteArray, String>? = withContext(Dispatchers.IO) {
    val embedded = if (!contentUri.isNullOrBlank() &&
        !contentUri.startsWith(DEMO_URI_PREFIX) &&
        !NoEmbeddedArtUriCache.hasKnownMissing(contentUri)
    ) {
        extractEmbeddedPictureBytesShared(context, contentUri)
    } else null
    if (embedded != null && embedded.isNotEmpty()) {
        return@withContext embedded to detectArtworkMime(embedded)
    }
    if (!artworkUri.isNullOrBlank()) {
        val bytes = runCatching {
            val uri = Uri.parse(artworkUri)
            when {
                artworkUri.startsWith("/") -> File(artworkUri).takeIf { it.exists() }?.readBytes()
                uri.scheme == "file" -> uri.path?.let { File(it) }?.takeIf { it.exists() }?.readBytes()
                else -> context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
        }.getOrNull()
        if (bytes != null && bytes.isNotEmpty()) {
            return@withContext bytes to detectArtworkMime(bytes)
        }
    }
    null
}

suspend fun prepareArtworkBytesForEmbed(
    raw: ByteArray,
    maxDimPx: Int = 1200
): Pair<ByteArray, String>? = withContext(Dispatchers.IO) {
    if (raw.isEmpty()) return@withContext null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

    val mime = detectArtworkMime(raw)
    // Always transcode WebP or oversized images to JPEG so TagLib / MediaMetadataRetriever can decode reliably
    if (mime != "image/webp" &&
        bounds.outWidth <= maxDimPx &&
        bounds.outHeight <= maxDimPx &&
        raw.size <= 1_400_000
    ) {
        return@withContext raw to mime
    }

    val decoded = decodeBoundedBitmap(raw, maxDimPx = maxDimPx) ?: return@withContext null
    val scaled = if (decoded.width > maxDimPx || decoded.height > maxDimPx) {
        val ratio = maxDimPx.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
        val w = (decoded.width * ratio).toInt().coerceAtLeast(1)
        val h = (decoded.height * ratio).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(decoded, w, h, true).also {
            if (it != decoded) decoded.recycle()
        }
    } else {
        decoded
    }
    val out = java.io.ByteArrayOutputStream()
    val compressed = scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)
    scaled.recycle()
    if (!compressed) return@withContext null
    val encoded = out.toByteArray()
    if (encoded.isEmpty()) null else encoded to "image/jpeg"
}

suspend fun prepareArtworkBytesForEmbed(
    context: Context,
    imageUri: Uri,
    maxDimPx: Int = 1200
): Pair<ByteArray, String>? = withContext(Dispatchers.IO) {
    val raw = runCatching {
        context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
    }.getOrNull() ?: return@withContext null
    prepareArtworkBytesForEmbed(raw, maxDimPx = maxDimPx)
}

private fun detectArtworkMime(bytes: ByteArray): String {
    if (bytes.size >= 8 &&
        bytes[0] == 0x89.toByte() &&
        bytes[1] == 0x50.toByte() &&
        bytes[2] == 0x4E.toByte() &&
        bytes[3] == 0x47.toByte()
    ) {
        return "image/png"
    }
    if (bytes.size >= 12 &&
        bytes[0] == 0x52.toByte() &&
        bytes[1] == 0x49.toByte() &&
        bytes[2] == 0x46.toByte() &&
        bytes[3] == 0x46.toByte()
    ) {
        return "image/webp"
    }
    return "image/jpeg"
}
@Composable
fun MiniEqualizerBars(
    isAnimating: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    val animated = isAnimating && !ext.isLiteSpeed && !ext.config.reducedMotion
    val phase = if (animated) {
        val transition = rememberInfiniteTransition(label = "eq_bars")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.283185f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "eq_phase"
        )
        p
    } else {
        -1f
    }

    Canvas(
        modifier = modifier
            .width(12.dp)
            .height(14.dp)
    ) {
        val barWidth = 2.5.dp.toPx()
        val gap = ((size.width - barWidth * 3f) / 2f).coerceAtLeast(1f)
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val f1 = if (phase >= 0f) 0.35f + 0.62f * ((sin(phase.toDouble()) + 1.0).toFloat() * 0.5f) else 0.55f
        val f2 = if (phase >= 0f) 0.32f + 0.68f * ((sin((phase + 2.1f).toDouble()) + 1.0).toFloat() * 0.5f) else 0.90f
        val f3 = if (phase >= 0f) 0.35f + 0.60f * ((sin((phase + 4.2f).toDouble()) + 1.0).toFloat() * 0.5f) else 0.42f
        val fracs = floatArrayOf(f1, f2, f3)
        for (i in 0..2) {
            val h = size.height * fracs[i].coerceIn(0.25f, 1f)
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = radius
            )
        }
    }
}

