package com.example.data.metadata

import com.example.core.model.MetadataCandidate
import com.example.core.model.ProviderId
import com.example.core.util.TextNormalizer
import com.example.data.db.DEMO_URI_PREFIX
import com.example.data.db.MetadataCacheDaoHelper
import com.example.data.db.TrackEntity
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.preferences.SettingsRepository
import kotlin.random.Random
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json as KotlinxJson
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlin.math.abs

// --- iTunes Search API ---
@JsonClass(generateAdapter = true)
data class ItunesSearchResponse(
    val resultCount: Int = 0,
    val results: List<ItunesTrackItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ItunesTrackItem(
    val trackId: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val collectionName: String? = null,
    val collectionArtistName: String? = null,
    val primaryGenreName: String? = null,
    val releaseDate: String? = null,
    val trackNumber: Int? = null,
    val trackCount: Int? = null,
    val discNumber: Int? = null,
    val trackTimeMillis: Long? = null,
    val artworkUrl100: String? = null
)

interface ItunesApi {
    @GET("search")
    suspend fun searchTracks(
        @Query("term") term: String,
        @Query("country") country: String = "US",
        @Query("media") media: String = "music",
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 15
    ): Response<ItunesSearchResponse>

    companion object {
        const val BASE_URL = "https://itunes.apple.com/"
    }
}

// --- Deezer Public Search API ---
@JsonClass(generateAdapter = true)
data class DeezerSearchResponse(
    val data: List<DeezerTrackItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DeezerTrackItem(
    val id: Long? = null,
    val title: String? = null,
    val duration: Int? = null,
    val artist: DeezerArtist? = null,
    val album: DeezerAlbum? = null
)

@JsonClass(generateAdapter = true)
data class DeezerArtist(val id: Long? = null, val name: String? = null)

@JsonClass(generateAdapter = true)
data class DeezerAlbum(
    val id: Long? = null,
    val title: String? = null,
    @Json(name = "cover_xl") val coverXl: String? = null,
    @Json(name = "cover_big") val coverBig: String? = null
)

@JsonClass(generateAdapter = true)
data class DeezerArtistSearchResponse(
    val data: List<DeezerArtistSearchItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DeezerArtistSearchItem(
    val id: Long? = null,
    val name: String? = null,
    @Json(name = "picture_xl") val pictureXl: String? = null,
    @Json(name = "picture_big") val pictureBig: String? = null,
    @Json(name = "picture_medium") val pictureMedium: String? = null
)

interface DeezerApi {
    @GET("search")
    suspend fun searchTracks(
        @Query("q") query: String,
        @Query("limit") limit: Int = 12
    ): Response<DeezerSearchResponse>

    @GET("search/artist")
    suspend fun searchArtists(
        @Query("q") query: String,
        @Query("limit") limit: Int = 12
    ): Response<DeezerArtistSearchResponse>

    companion object {
        const val BASE_URL = "https://api.deezer.com/"
    }
}

// --- MusicBrainz v2 API ---
@JsonClass(generateAdapter = true)
data class MusicBrainzSearchResponse(
    val recordings: List<MusicBrainzRecording> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MusicBrainzRecording(
    val id: String = "",
    val score: Int? = null,
    val title: String? = null,
    val length: Long? = null,
    @Json(name = "artist-credit") val artistCredit: List<MusicBrainzArtistCredit>? = null,
    val releases: List<MusicBrainzRelease>? = null,
    val isrcs: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class MusicBrainzArtistCredit(
    val name: String? = null,
    val artist: MusicBrainzArtist? = null
)

@JsonClass(generateAdapter = true)
data class MusicBrainzArtist(val name: String? = null)

@JsonClass(generateAdapter = true)
data class MusicBrainzRelease(
    val id: String? = null,
    val title: String? = null,
    val date: String? = null,
    @Json(name = "track-count") val trackCount: Int? = null,
    @Json(name = "cover-art-archive") val coverArtArchive: CoverArtArchiveStatus? = null
)

@JsonClass(generateAdapter = true)
data class CoverArtArchiveStatus(
    val artwork: Boolean? = null,
    val front: Boolean? = null
)

interface MusicBrainzApi {
    @GET("ws/2/recording")
    suspend fun searchRecordings(
        @Query("query") luceneQuery: String,
        @Query("inc") inc: String = "releases+artist-credits+isrcs",
        @Query("fmt") fmt: String = "json",
        @Query("limit") limit: Int = 10,
        @Header("User-Agent") userAgent: String = "CadenceMusicPlayer/1.0.0 (cadence-player.local)"
    ): Response<MusicBrainzSearchResponse>

    companion object {
        const val BASE_URL = "https://musicbrainz.org/"
    }
}

// --- Discogs Database Search API ---
@JsonClass(generateAdapter = true)
data class DiscogsSearchResponse(
    val results: List<DiscogsResult> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DiscogsResult(
    val id: Long? = null,
    val title: String? = null,
    val year: String? = null,
    val genre: List<String>? = null,
    val label: List<String>? = null,
    @Json(name = "cover_image") val coverImage: String? = null
)

interface DiscogsApi {
    @GET("database/search")
    suspend fun search(
        @Query("q") query: String,
        @Query("type") type: String = "release",
        @Query("per_page") perPage: Int = 8,
        @Header("Authorization") authHeader: String,
        @Header("User-Agent") userAgent: String = "CadenceMusicPlayer/1.0.0"
    ): Response<DiscogsSearchResponse>

    companion object {
        const val BASE_URL = "https://api.discogs.com/"
    }
}


sealed class MetadataLookupResult {
    data class Success(
        val candidates: List<MetadataCandidate>,
        val providerNotices: List<String> = emptyList()
    ) : MetadataLookupResult()

    data class OfflineOrDisabled(val message: String) : MetadataLookupResult()
}

class MetadataRepository(
    private val settingsRepository: SettingsRepository,
    private val cacheHelper: MetadataCacheDaoHelper,
    private val okHttpClientProvider: () -> OkHttpClient
) {
    private val moshi: Moshi by lazy {
        Moshi.Builder().build()
    }
    private val cacheJson: KotlinxJson by lazy {
        KotlinxJson {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
    private val mbMutex = Mutex()
    private var lastMbRequestAt = 0L

    private val itunesApi: ItunesApi by lazy {
        Retrofit.Builder().baseUrl(ItunesApi.BASE_URL).client(okHttpClientProvider())
            .addConverterFactory(MoshiConverterFactory.create(moshi)).build().create(ItunesApi::class.java)
    }
    private val deezerApi: DeezerApi by lazy {
        Retrofit.Builder().baseUrl(DeezerApi.BASE_URL).client(okHttpClientProvider())
            .addConverterFactory(MoshiConverterFactory.create(moshi)).build().create(DeezerApi::class.java)
    }
    private val musicBrainzApi: MusicBrainzApi by lazy {
        Retrofit.Builder().baseUrl(MusicBrainzApi.BASE_URL).client(okHttpClientProvider())
            .addConverterFactory(MoshiConverterFactory.create(moshi)).build().create(MusicBrainzApi::class.java)
    }
    private val discogsApi: DiscogsApi by lazy {
        Retrofit.Builder().baseUrl(DiscogsApi.BASE_URL).client(okHttpClientProvider())
            .addConverterFactory(MoshiConverterFactory.create(moshi)).build().create(DiscogsApi::class.java)
    }

    suspend fun searchMetadata(
        track: TrackEntity,
        settings: AppSettingsSnapshot,
        customQuery: String? = null
    ): MetadataLookupResult = withContext(Dispatchers.IO) {
        if (!settings.networkLookupsEnabled) {
            return@withContext MetadataLookupResult.OfflineOrDisabled("Network metadata lookups are disabled in Privacy settings.")
        }
        val queryText = customQuery?.takeIf { it.isNotBlank() }
            ?: listOf(track.artist, track.title)
                .filter { it.isNotBlank() && it != "Unknown Artist" }
                .joinToString(" ")
                .ifBlank { track.fileName }

        val candidates = mutableListOf<MetadataCandidate>()
        val notices = mutableListOf<String>()

        for (provider in settings.metadataProviderPriority) {
            when (provider) {
                ProviderId.ITUNES -> candidates.addAll(queryItunesUs(track, queryText))
                ProviderId.DEEZER -> candidates.addAll(queryDeezer(track, queryText))
                ProviderId.MUSICBRAINZ -> candidates.addAll(queryMusicBrainz(track, queryText))
                ProviderId.DISCOGS -> {
                    val token = settingsRepository.resolveDiscogsToken(settings)
                    if (token.isNotBlank()) {
                        candidates.addAll(queryDiscogs(track, queryText, token))
                    }
                }
                ProviderId.ACOUSTID -> {
                    val key = settingsRepository.resolveAcoustIdKey(settings)
                    if (key.isNotBlank()) {
                        notices.add("AcoustID key active; acoustic fingerprint lookup requires Chromaprint fingerprint.")
                    }
                }
                else -> Unit
            }
        }

        val ranked = candidates.sortedByDescending { it.confidenceScore }
        MetadataLookupResult.Success(ranked, notices)
    }

    private suspend fun queryItunesUs(track: TrackEntity, query: String): List<MetadataCandidate> {
        val cacheKey = "itunes_us:${TextNormalizer.normalizeForSearch(query)}"
        readCachedList(cacheKey)?.let { return it }

        val list = runCatching {
            val resp = itunesApi.searchTracks(term = query, country = "US", media = "music", entity = "song", limit = 15)
            if (!resp.isSuccessful) return emptyList()
            resp.body()?.results.orEmpty().map { item ->
                val highResArt = item.artworkUrl100?.replace(Regex("\\d+x\\d+bb"), "1200x1200bb")
                val year = item.releaseDate?.take(4)?.toIntOrNull()
                val title = item.trackName.orEmpty()
                val artist = item.artistName.orEmpty()
                MetadataCandidate(
                    provider = ProviderId.ITUNES,
                    externalId = (item.trackId ?: 0L).toString(),
                    title = title,
                    artist = artist,
                    album = item.collectionName,
                    albumArtist = item.collectionArtistName ?: item.artistName,
                    genre = item.primaryGenreName,
                    releaseDate = item.releaseDate?.take(10),
                    year = year,
                    trackNumber = item.trackNumber,
                    totalTracks = item.trackCount,
                    discNumber = item.discNumber,
                    durationMs = item.trackTimeMillis,
                    artworkUrl = highResArt,
                    confidenceScore = scoreMatch(track, title, artist, item.collectionName, item.trackTimeMillis, null)
                )
            }
        }.getOrDefault(emptyList())

        if (list.isNotEmpty()) writeCachedList(cacheKey, ProviderId.ITUNES, list)
        return list
    }

    private suspend fun queryDeezer(track: TrackEntity, query: String): List<MetadataCandidate> {
        val cacheKey = "deezer:${TextNormalizer.normalizeForSearch(query)}"
        readCachedList(cacheKey)?.let { return it }

        val list = runCatching {
            val resp = deezerApi.searchTracks(query = query)
            if (!resp.isSuccessful) return emptyList()
            resp.body()?.data.orEmpty().map { item ->
                val title = item.title.orEmpty()
                val artist = item.artist?.name.orEmpty()
                val album = item.album?.title
                val durMs = item.duration?.let { it * 1000L }
                MetadataCandidate(
                    provider = ProviderId.DEEZER,
                    externalId = (item.id ?: 0L).toString(),
                    title = title,
                    artist = artist,
                    album = album,
                    albumArtist = artist,
                    durationMs = durMs,
                    artworkUrl = item.album?.coverXl ?: item.album?.coverBig,
                    confidenceScore = scoreMatch(track, title, artist, album, durMs, null)
                )
            }
        }.getOrDefault(emptyList())

        if (list.isNotEmpty()) writeCachedList(cacheKey, ProviderId.DEEZER, list)
        return list
    }

    private suspend fun queryMusicBrainz(track: TrackEntity, query: String): List<MetadataCandidate> {
        val cacheKey = "mb:${TextNormalizer.normalizeForSearch(query)}"
        readCachedList(cacheKey)?.let { return it }

        // Respect MusicBrainz 1 req/sec rate limit
        mbMutex.withLock {
            val elapsed = System.currentTimeMillis() - lastMbRequestAt
            if (elapsed < 1050L) delay(1050L - elapsed)
            lastMbRequestAt = System.currentTimeMillis()
        }

        val lucene = if (track.title.isNotBlank() && track.artist.isNotBlank() && track.artist != "Unknown Artist") {
            "recording:\"${track.title.replace("\"", "")}\" AND artist:\"${track.artist.replace("\"", "")}\""
        } else {
            query
        }

        val list = runCatching {
            val resp = musicBrainzApi.searchRecordings(luceneQuery = lucene)
            if (!resp.isSuccessful) return emptyList()
            resp.body()?.recordings.orEmpty().map { rec ->
                val artist = rec.artistCredit?.joinToString("") { (it.name ?: it.artist?.name).orEmpty() }.orEmpty()
                val release = rec.releases?.firstOrNull()
                val caaFront = if (release?.id != null && release.coverArtArchive?.front == true) {
                    "https://coverartarchive.org/release/${release.id}/front"
                } else null
                val isrc = rec.isrcs?.firstOrNull()
                val title = rec.title.orEmpty()
                MetadataCandidate(
                    provider = ProviderId.MUSICBRAINZ,
                    externalId = rec.id,
                    title = title,
                    artist = artist,
                    album = release?.title,
                    releaseDate = release?.date,
                    year = release?.date?.take(4)?.toIntOrNull(),
                    totalTracks = release?.trackCount,
                    durationMs = rec.length,
                    isrc = isrc,
                    artworkUrl = caaFront,
                    confidenceScore = scoreMatch(track, title, artist, release?.title, rec.length, isrc)
                )
            }
        }.getOrDefault(emptyList())

        if (list.isNotEmpty()) writeCachedList(cacheKey, ProviderId.MUSICBRAINZ, list)
        return list
    }

    private suspend fun queryDiscogs(track: TrackEntity, query: String, token: String): List<MetadataCandidate> {
        return runCatching {
            val resp = discogsApi.search(query = query, authHeader = "Discogs token=$token")
            if (!resp.isSuccessful) return emptyList()
            resp.body()?.results.orEmpty().map { r ->
                val parts = r.title.orEmpty().split(" - ", limit = 2)
                val artist = if (parts.size == 2) parts[0].trim() else track.artist
                val albumTitle = if (parts.size == 2) parts[1].trim() else r.title.orEmpty()
                MetadataCandidate(
                    provider = ProviderId.DISCOGS,
                    externalId = (r.id ?: 0L).toString(),
                    title = track.title,
                    artist = artist,
                    album = albumTitle,
                    year = r.year?.toIntOrNull(),
                    genre = r.genre?.firstOrNull(),
                    recordLabel = r.label?.firstOrNull(),
                    artworkUrl = r.coverImage,
                    confidenceScore = scoreMatch(track, track.title, artist, albumTitle, null, null) * 0.9f
                )
            }
        }.getOrDefault(emptyList())
    }


    suspend fun searchArtistArtworkCandidates(
        artistQuery: String,
        settings: AppSettingsSnapshot
    ): MetadataLookupResult = withContext(Dispatchers.IO) {
        if (!settings.networkLookupsEnabled) {
            return@withContext MetadataLookupResult.OfflineOrDisabled(
                "Network lookups are disabled in Settings -> Privacy."
            )
        }
        val clean = artistQuery.trim()
        if (clean.isBlank()) return@withContext MetadataLookupResult.Success(emptyList())

        val candidates = mutableListOf<MetadataCandidate>()
        // 1. Deezer artist portraits (direct artist photos)
        runCatching {
            val resp = deezerApi.searchArtists(query = clean, limit = 10)
            if (resp.isSuccessful) {
                resp.body()?.data.orEmpty().forEach { item ->
                    val art = item.pictureXl ?: item.pictureBig ?: item.pictureMedium
                    val name = item.name.orEmpty()
                    if (!art.isNullOrBlank() && name.isNotBlank()) {
                        candidates += MetadataCandidate(
                            provider = ProviderId.DEEZER,
                            externalId = "artist_${item.id ?: name}",
                            title = name,
                            artist = name,
                            album = "Artist Portrait",
                            artworkUrl = art,
                            confidenceScore = TextNormalizer.similarity(clean, name)
                        )
                    }
                }
            }
        }
        // 2. iTunes artist/album artwork fallback
        runCatching {
            val resp = itunesApi.searchTracks(term = clean, country = "US", media = "music", entity = "album", limit = 10)
            if (resp.isSuccessful) {
                resp.body()?.results.orEmpty().forEach { item ->
                    val highResArt = item.artworkUrl100?.replace(Regex("\\d+x\\d+bb"), "1000x1000bb")
                    val artist = item.artistName.orEmpty()
                    if (!highResArt.isNullOrBlank()) {
                        candidates += MetadataCandidate(
                            provider = ProviderId.ITUNES,
                            externalId = "album_${item.trackId ?: highResArt.hashCode()}",
                            title = item.collectionName ?: artist,
                            artist = artist.ifBlank { clean },
                            album = item.collectionName ?: "Album Artwork",
                            artworkUrl = highResArt,
                            confidenceScore = TextNormalizer.similarity(clean, artist) * 0.9f
                        )
                    }
                }
            }
        }
        val deduped = candidates
            .filter { !it.artworkUrl.isNullOrBlank() }
            .distinctBy { it.artworkUrl }
            .sortedByDescending { it.confidenceScore }
        MetadataLookupResult.Success(deduped)
    }

    suspend fun downloadFullResArtworkBytes(url: String): ByteArray? = withContext(Dispatchers.IO) {
        val normalized = url.trim().let {
            if (it.startsWith("http://", ignoreCase = true)) "https://" + it.substring(7) else it
        }
        val candidates = buildList {
            if (normalized.isNotBlank()) add(normalized)
            val itunesResRegex = Regex("(1200x1200bb|1000x1000bb)")
            if (itunesResRegex.containsMatchIn(normalized)) {
                add(normalized.replace(itunesResRegex, "600x600bb"))
                add(normalized.replace(itunesResRegex, "100x100bb"))
            }
            if (url.trim().isNotBlank() && url.trim() != normalized) {
                add(url.trim())
            }
        }.distinct()

        for (candidateUrl in candidates) {
            val bytes = runCatching {
                val req = Request.Builder()
                    .url(candidateUrl)
                    .header("User-Agent", LrcLibApiUserAgent)
                    .build()
                okHttpClientProvider().newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val contentType = resp.header("Content-Type").orEmpty()
                    if (contentType.isNotBlank() && !contentType.startsWith("image/", ignoreCase = true) && !contentType.contains("octet-stream", ignoreCase = true)) {
                        return@use null
                    }
                    resp.body?.bytes()
                }
            }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    return@withContext bytes
                }
            }
        }
        null
    }

    private fun scoreMatch(
        track: TrackEntity,
        candTitle: String,
        candArtist: String,
        candAlbum: String?,
        candDurationMs: Long?,
        candIsrc: String?
    ): Float {
        if (!candIsrc.isNullOrBlank() && candIsrc.equals(track.isrc, ignoreCase = true)) {
            return 0.99f
        }
        val titleSim = TextNormalizer.similarity(track.title, candTitle)
        val artistSim = if (track.artist.isNotBlank() && track.artist != "Unknown Artist") {
            TextNormalizer.similarity(track.artist, candArtist)
        } else 0.6f
        val albumSim = if (!candAlbum.isNullOrBlank() && track.album.isNotBlank() && track.album != "Unknown Album") {
            TextNormalizer.similarity(track.album, candAlbum)
        } else 0.5f
        val durScore = if (candDurationMs != null && track.durationMs > 0) {
            val diffSec = abs(candDurationMs - track.durationMs) / 1000.0
            (1.0 - (diffSec / 18.0)).coerceIn(0.0, 1.0).toFloat()
        } else 0.65f
        return ((titleSim * 0.45f) + (artistSim * 0.30f) + (albumSim * 0.10f) + (durScore * 0.15f)).coerceIn(0f, 1f)
    }

    private suspend fun readCachedList(key: String): List<MetadataCandidate>? {
        val raw = cacheHelper.getFreshJson(key, maxAgeMs = TimeUnit.DAYS.toMillis(7)) ?: return null
        return runCatching { cacheJson.decodeFromString<List<MetadataCandidate>>(raw) }.getOrNull()
    }

    suspend fun fetchRandomDemoLibraryFromItunes(
        batchCount: Int = 6,
        perQueryLimit: Int = 30
    ): Result<List<TrackEntity>> = withContext(Dispatchers.IO) {
        val random = Random(System.currentTimeMillis())
        val selectedTerms = DEMO_SEED_TERMS.shuffled(random).take(batchCount.coerceIn(1, DEMO_SEED_TERMS.size))
        val collected = mutableListOf<ItunesTrackItem>()
        var lastError: Throwable? = null
        var hadSuccessfulCall = false

        for (term in selectedTerms) {
            runCatching {
                val resp = itunesApi.searchTracks(
                    term = term,
                    country = "US",
                    media = "music",
                    entity = "song",
                    limit = perQueryLimit.coerceIn(10, 50)
                )
                if (resp.isSuccessful) {
                    hadSuccessfulCall = true
                    collected.addAll(resp.body()?.results.orEmpty())
                } else {
                    lastError = IllegalStateException("iTunes API HTTP ${resp.code()}")
                }
            }.onFailure { err ->
                lastError = err
            }
        }

        val mapped = buildDemoLibraryFromItunesItems(
            items = collected,
            nowMs = System.currentTimeMillis(),
            random = random
        )
        if (mapped.isEmpty()) {
            val msg = if (!hadSuccessfulCall) {
                lastError?.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not reach iTunes Search API. Check your internet connection."
            } else {
                "iTunes Search API returned no music tracks for the random seed queries."
            }
            Result.failure(IllegalStateException(msg, lastError))
        } else {
            Result.success(mapped)
        }
    }

    private suspend fun writeCachedList(key: String, provider: ProviderId, items: List<MetadataCandidate>) {
        val json = cacheJson.encodeToString(items)
        cacheHelper.putJson(key, provider.name, json)
    }

    companion object {
        private const val LrcLibApiUserAgent = "CadenceMusicPlayer/1.0.0 (cadence-player.local)"

        private val DEMO_SEED_TERMS = listOf(
            "indie pop", "electronic", "synthwave", "jazz", "rock", "ambient",
            "acoustic", "neo soul", "alternative", "classical", "hip hop", "lo-fi",
            "blues", "funk", "disco", "folk", "r&b", "soundtrack",
            "midnight", "dream", "summer", "neon", "echo", "horizon"
        )

        private val ARTWORK_DIM_REGEX = Regex("\\d+x\\d+bb")

        fun upscaleItunesArtworkUrl(rawUrl: String?): String? {
            val clean = rawUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
            val https = if (clean.startsWith("http://", ignoreCase = true)) {
                "https://" + clean.substring(7)
            } else clean
            return https.replace(ARTWORK_DIM_REGEX, "600x600bb")
        }

        fun mapItunesItemToDemoTrack(
            item: ItunesTrackItem,
            index: Int,
            nowMs: Long = System.currentTimeMillis(),
            random: Random = Random.Default
        ): TrackEntity? {
            val title = item.trackName?.trim()?.takeIf { it.isNotBlank() } ?: return null
            val artist = item.artistName?.trim()?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
            val album = item.collectionName?.trim()?.takeIf { it.isNotBlank() } ?: "$title - Single"
            val albumArtist = item.collectionArtistName?.trim()?.takeIf { it.isNotBlank() } ?: artist
            val genre = item.primaryGenreName?.trim().orEmpty()
            val releaseDate = item.releaseDate?.trim()?.take(10).orEmpty()
            val year = releaseDate.take(4).toIntOrNull()?.coerceIn(1900, 2100) ?: 0
            val durationMs = (item.trackTimeMillis ?: 195_000L).coerceIn(15_000L, 3_600_000L)
            val extId = item.trackId?.takeIf { it > 0L }
                ?: abs("${title.lowercase()}|${artist.lowercase()}|${album.lowercase()}".hashCode().toLong()).coerceAtLeast(1L)
            val contentUri = "${DEMO_URI_PREFIX}itunes/$extId"
            val artworkUri = upscaleItunesArtworkUrl(item.artworkUrl100)
            val albumId = abs("${album.lowercase()}||${albumArtist.lowercase()}".hashCode().toLong()).coerceAtLeast(1L)

            val nowSec = nowMs / 1000L
            val dateAddedSec = nowSec - (index.toLong() * 3_600L) - random.nextLong(60L, 3_600L)
            val roll = random.nextFloat()
            val isFavorite = roll < 0.16f
            val rating = when {
                isFavorite -> random.nextInt(4, 6)
                roll < 0.28f -> random.nextInt(3, 6)
                else -> 0
            }
            val hasPlays = roll < 0.34f
            val playCount = if (hasPlays) random.nextInt(1, 18) else 0
            val totalListenMs = if (playCount > 0) durationMs * playCount else 0L
            val lastPlayedAt = if (playCount > 0) {
                nowMs - random.nextLong(10L * 60_000L, 7L * 24L * 3_600_000L)
            } else 0L
            val lastResumePosMs = if (durationMs > 120_000L && random.nextFloat() < 0.10f) {
                (durationMs / 3L).coerceAtLeast(20_000L)
            } else 0L

            val normSearch = TextNormalizer.normalizeForSearch("$title $artist $album $albumArtist $genre")
            return TrackEntity(
                mediaStoreId = null,
                contentUri = contentUri,
                filePath = "",
                fileName = "$artist - $title.m4a",
                folderPath = "",
                folderName = "iTunes Demo Catalog",
                title = title,
                artist = artist,
                album = album,
                albumArtist = albumArtist,
                genre = genre,
                releaseDate = releaseDate,
                year = year,
                trackNumber = item.trackNumber ?: ((index % 12) + 1),
                totalTracks = item.trackCount ?: 0,
                discNumber = item.discNumber ?: 1,
                durationMs = durationMs,
                fileSizeBytes = 0L,
                dateAddedSec = dateAddedSec,
                dateModifiedSec = dateAddedSec,
                format = "M4A",
                codec = "AAC",
                bitrateKbps = 256,
                sampleRateHz = 44100,
                bitDepth = 16,
                channels = 2,
                albumId = albumId,
                artworkUri = artworkUri,
                hasEmbeddedArtwork = false,
                hasLyrics = false,
                isFavorite = isFavorite,
                rating = rating,
                playCount = playCount,
                totalListenMs = totalListenMs,
                lastPlayedAt = lastPlayedAt,
                lastResumePosMs = lastResumePosMs,
                normalizedSearch = normSearch,
                isAvailable = true,
                lastScannedAt = nowMs
            )
        }

        fun buildDemoLibraryFromItunesItems(
            items: List<ItunesTrackItem>,
            nowMs: Long = System.currentTimeMillis(),
            random: Random = Random.Default
        ): List<TrackEntity> {
            val seenIds = HashSet<Long>()
            val seenPairs = HashSet<String>()
            val deduped = items.filter { item ->
                val titleKey = item.trackName?.trim()?.lowercase().orEmpty()
                val artistKey = item.artistName?.trim()?.lowercase().orEmpty()
                if (titleKey.isBlank()) return@filter false
                val tid = item.trackId
                if (tid != null && tid > 0L && !seenIds.add(tid)) return@filter false
                seenPairs.add("$titleKey\u0000$artistKey")
            }
            return deduped.shuffled(random).mapIndexedNotNull { idx, item ->
                mapItunesItemToDemoTrack(item, idx, nowMs, random)
            }
        }
    }
}
