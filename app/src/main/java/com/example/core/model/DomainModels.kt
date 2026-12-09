package com.example.core.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

@Serializable
enum class ThemeBaseMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED_BLACK
}

@Serializable
enum class NowPlayingStyle(val label: String) {
    CLASSIC("Classic"),
    MINIMAL("Minimal"),
    ARTWORK_FOCUSED("Artwork Focused"),
    COMPACT("Compact"),
    FULL_SCREEN("Full Screen")
}

@Serializable
enum class MiniPlayerStyle(val label: String) {
    STANDARD("Docked Bar"),
    ELEVATED_CARD("Floating Card"),
    MINIMAL("Compact Strip")
}

@Serializable
enum class CardAppearance(val label: String) {
    ELEVATED("Elevated Surface"),
    OUTLINED("Crisp Hairline"),
    FLAT("Minimal Flat")
}

@Serializable
enum class UiDensity(val label: String, val rowVerticalPaddingDp: Int) {
    COMPACT("Compact", 8),
    COMFORTABLE("Comfortable", 12),
    SPACIOUS("Spacious", 16)
}

@Serializable
enum class LyricsBackgroundMode(val label: String) {
    THEME("Theme"),
    DARK("Dark"),
    LIGHT("Light"),
    ARTWORK("Artwork")
}

@Serializable
enum class AppFontFamily(val label: String, val description: String) {
    SYSTEM_DEFAULT("System Default", "Device system Roboto / sans-serif font"),
    PLUS_JAKARTA_INTER("Jakarta & Inter", "Geometric display headings with Inter body"),
    INTER_CLEAN("Inter", "Neutral clean UI typography throughout"),
    CLASSIC_SANS("Classic Sans", "Standard crisp sans-serif family"),
    EDITORIAL_SERIF("Editorial Serif", "Classic bookish serif typography"),
    JETBRAINS_MONO("Monospace", "Technical fixed-width typography")
}

@Serializable
enum class PerformanceMode(val label: String, val description: String) {
    AUTO("Auto (Recommended)", "Automatically enables LiteSpeed on Android 7–9 & low-RAM devices"),
    LITESPEED("LiteSpeed", "Zero heavy shadows, ultra-fast animations & low-memory artwork"),
    STANDARD("Standard", "Full visual elevation, blur halos & spring transitions")
}

@Serializable
enum class DoubleTapCoverAction(val label: String) {
    PLAY_PAUSE("Play / Pause"),
    FAVORITE("Toggle Favorite"),
    TOGGLE_DISC("Toggle Disc Spin"),
    NONE("Disabled")
}

@Serializable
enum class ThemeTonalStyle(val label: String, val description: String) {
    TONAL_SPOT("Tonal Spot", "Balanced Material You seed tinting"),
    EXPRESSIVE("Expressive", "Playful harmonized secondary & tertiary tones"),
    VIBRANT("Vibrant", "Rich saturated accents & vivid containers"),
    MONOCHROME("Monochrome", "Editorial grayscale & crisp ink contrast"),
    CLASSIC_SLATE("Classic Slate", "Clean crisp neutral slate surfaces")
}

@Serializable
enum class ArtworkThemeIntensity(val label: String) {
    SUBTLE("Subtle"),
    BALANCED("Balanced"),
    VIVID("Vivid")
}

@Serializable
enum class ArtistArtworkStyle(val label: String, val description: String) {
    TOP_ALBUM("Top Album Cover (Default)", "Show the cover of the artist's top album, falling back to initial letter"),
    FIRST_LETTER("First Letter Badge", "Show a colorful monogram with the artist's initial letter"),
    ICON("Artist Icon", "Show a classic Material artist icon")
}

@Serializable
enum class KaraokePreset(
    val label: String,
    val vocalReduction: Float,
    val preserveBass: Boolean,
    val description: String
) {
    INSTRUMENTAL("Full Instrumental", 0.92f, true, "Maximum center-vocal removal with bass lock"),
    GUIDE_VOCAL("Guide Vocal", 0.52f, true, "Softens lead vocals while keeping a practice guide"),
    ACCOMPANIMENT("Clear Backing", 0.78f, true, "Balanced vocal suppression preserving stereo warmth"),
    CUSTOM("Custom", 0.85f, true, "Fine-tuned vocal attenuation and bass control")
}

object KaraokeVocalMethodSerializer : KSerializer<KaraokeVocalMethod> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("KaraokeVocalMethod", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: KaraokeVocalMethod) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): KaraokeVocalMethod {
        runCatching { decoder.decodeString() }
        return KaraokeVocalMethod.AI_MODEL
    }
}

@Serializable(with = KaraokeVocalMethodSerializer::class)
enum class KaraokeVocalMethod(val label: String, val description: String) {
    AI_MODEL(
        label = "Neural MDX-Net AI",
        description = "Offline ONNX stem separation — caches partial progress and separates any seek position"
    )
}

@Serializable
enum class KaraokeUnloadedSegmentMode(val label: String, val description: String) {
    SPECTRAL_FALLBACK(
        label = "Use Spectral AI",
        description = "Play real-time Spectral vocal removal until the downloaded AI model finishes this segment"
    ),
    WAIT_LOADING(
        label = "Pause & Loading",
        description = "Show a loading state in place of Play/Pause while separating this segment, then continue playing automatically"
    )
}

@Serializable
data class KaraokeAiModelSpec(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val fileName: String,
    val approxSizeMb: Int,
    val primaryUrl: String,
    val fallbackUrl: String,
    val defaultNFft: Int,
    val defaultHop: Int,
    val defaultDimF: Int,
    val defaultDimT: Int,
    val defaultCompensate: Float,
    val defaultPrimaryStemIsVocals: Boolean,
    val recommendedForOlderDevices: Boolean = false
)

object KaraokeAiModels {
    val ALL: List<KaraokeAiModelSpec> = listOf(
        KaraokeAiModelSpec(
            id = "UVR_MDXNET_1_9703",
            displayName = "UVR MDX-Net 1 (Fast Mobile)",
            subtitle = "Lightweight vocal remover (~28 MB) — fastest on mobile & older phones",
            fileName = "UVR_MDXNET_1_9703.onnx",
            approxSizeMb = 28,
            primaryUrl = "https://github.com/TRvlvr/model_repo/releases/download/all_public_uvr_models/UVR_MDXNET_1_9703.onnx",
            fallbackUrl = "https://huggingface.co/seanghay/uvr_models/resolve/main/UVR_MDXNET_1_9703.onnx",
            defaultNFft = 6144,
            defaultHop = 1024,
            defaultDimF = 2048,
            defaultDimT = 256,
            defaultCompensate = 1.035f,
            defaultPrimaryStemIsVocals = true,
            recommendedForOlderDevices = true
        ),
        KaraokeAiModelSpec(
            id = "UVR_MDXNET_KARA_2",
            displayName = "UVR MDX-Net Karaoke 2",
            subtitle = "Tuned for karaoke (~53 MB) — removes lead vocals while keeping backing harmonies",
            fileName = "UVR_MDXNET_KARA_2.onnx",
            approxSizeMb = 53,
            primaryUrl = "https://huggingface.co/notabilia/uvr5-models/resolve/main/UVR_MDXNET_KARA_2.onnx",
            fallbackUrl = "https://github.com/TRvlvr/model_repo/releases/download/all_public_uvr_models/UVR_MDXNET_KARA_2.onnx",
            defaultNFft = 6144,
            defaultHop = 1024,
            defaultDimF = 2048,
            defaultDimT = 256,
            defaultCompensate = 1.035f,
            defaultPrimaryStemIsVocals = true
        ),
        KaraokeAiModelSpec(
            id = "UVR_MDXNET_INST_HQ_3",
            displayName = "UVR MDX-Net Inst HQ 3",
            subtitle = "Full-band instrumental extraction (~64 MB) — cleanest studio backing track",
            fileName = "UVR-MDX-NET-Inst_HQ_3.onnx",
            approxSizeMb = 64,
            primaryUrl = "https://huggingface.co/seanghay/uvr_models/resolve/main/UVR-MDX-NET-Inst_HQ_3.onnx",
            fallbackUrl = "https://github.com/TRvlvr/model_repo/releases/download/all_public_uvr_models/UVR-MDX-NET-Inst_HQ_3.onnx",
            defaultNFft = 6144,
            defaultHop = 1024,
            defaultDimF = 3072,
            defaultDimT = 256,
            defaultCompensate = 1.035f,
            defaultPrimaryStemIsVocals = false
        )
    )

    fun byId(id: String): KaraokeAiModelSpec = ALL.firstOrNull { it.id == id } ?: ALL.first()
}

@Serializable
data class ThemeConfig(
    val presetId: String = "monochrome_ink",
    val baseMode: ThemeBaseMode = ThemeBaseMode.SYSTEM,
    val primaryHex: Long = 0xFFE2E8F0,
    val secondaryHex: Long = 0xFF94A3B8,
    val tonalStyle: ThemeTonalStyle = ThemeTonalStyle.MONOCHROME,
    val customBackgroundHex: Long? = null,
    val customSurfaceHex: Long? = null,
    val useArtworkColors: Boolean = true,
    val useDynamicSystemColors: Boolean = false,
    val artworkThemeAppWide: Boolean = true,
    val artworkCornerRadiusDp: Int = 10,
    val cardAppearance: CardAppearance = CardAppearance.FLAT,
    val density: UiDensity = UiDensity.COMFORTABLE,
    val fontFamily: AppFontFamily = AppFontFamily.SYSTEM_DEFAULT,
    val fontScale: Float = 1.0f,
    val reducedMotion: Boolean = false,
    val nowPlayingStyle: NowPlayingStyle = NowPlayingStyle.CLASSIC,
    val miniPlayerStyle: MiniPlayerStyle = MiniPlayerStyle.STANDARD,
    val artworkThemeIntensity: ArtworkThemeIntensity = ArtworkThemeIntensity.BALANCED
)

@Serializable
enum class HomeLayoutMode(val label: String, val description: String) {
    EDITORIAL("Editorial Classic", "Featured spotlight, bookmarks bar & rich shelves"),
    DASHBOARD("Compact Dashboard", "Dense quick stats, Studio tools row & streamlined shelves"),
    SHOWCASE("Artwork Showcase", "Bold hero card, prominent Made For You collages & wide covers"),
    MINIMAL("Minimal Focus", "Clean distraction-free spotlight, shortcuts & continue listening"),
    COMPACT_FEED("Compact Feed", "Streamlined high-density track lists & instant discovery feed"),
    CURATED_STACK("Curated Stack", "Playlists, mixes & artist shelves stacked upfront");

    fun showsVibeTrackLists(): Boolean = this !in setOf(MINIMAL, DASHBOARD)
}

@Serializable
enum class NavDestinationKey(val label: String) {
    HOME("Home"),
    ARTISTS("Artists"),
    ALBUMS("Albums"),
    FILES("Files"),
    PLAYLISTS("Playlists"),
    SONGS("Songs"),
    GENRES("Genres"),
    YEARS("Years"),
    COMPOSERS("Composers"),
    SMART_VIEWS("Smart Views"),
    BOOKMARKS("Bookmarks"),
    TOOLS("Tools"),
    LIBRARY("Library"),
    SEARCH("Search"),
    SETTINGS("Settings")
}

data class NavBarLayoutPreset(
    val id: String,
    val label: String,
    val badge: String?,
    val description: String,
    val visibleTabs: List<NavDestinationKey>
) {
    val fullOrder: List<NavDestinationKey>
        get() = (visibleTabs + NavDestinationKey.entries.filter { it !in visibleTabs }).distinct()

    val hidden: Set<NavDestinationKey>
        get() = NavDestinationKey.entries.toSet() - visibleTabs.toSet()

    fun matches(navOrder: List<NavDestinationKey>, hiddenNavItems: Set<NavDestinationKey>): Boolean {
        val visible = navOrder.filter { it !in hiddenNavItems }.take(5)
        return visible == visibleTabs
    }
}

object NavBarLayoutPresets {
    val MAIN = NavBarLayoutPreset(
        id = "main",
        label = "Main",
        badge = "Default",
        description = "Home, Library, Search & Settings",
        visibleTabs = listOf(
            NavDestinationKey.HOME,
            NavDestinationKey.LIBRARY,
            NavDestinationKey.SEARCH,
            NavDestinationKey.SETTINGS
        )
    )

    val ESSENTIAL_3 = NavBarLayoutPreset(
        id = "essential_3",
        label = "Essential 3",
        badge = null,
        description = "Home, Search & Settings",
        visibleTabs = listOf(
            NavDestinationKey.HOME,
            NavDestinationKey.SEARCH,
            NavDestinationKey.SETTINGS
        )
    )

    val CLASSIC_5 = NavBarLayoutPreset(
        id = "classic_5",
        label = "Classic 5",
        badge = null,
        description = "Home, Artists, Albums, Files & Playlists",
        visibleTabs = listOf(
            NavDestinationKey.HOME,
            NavDestinationKey.ARTISTS,
            NavDestinationKey.ALBUMS,
            NavDestinationKey.FILES,
            NavDestinationKey.PLAYLISTS
        )
    )

    val STUDIO_5 = NavBarLayoutPreset(
        id = "studio_5",
        label = "Studio 5",
        badge = null,
        description = "Home, Library, Tools, Search & Settings",
        visibleTabs = listOf(
            NavDestinationKey.HOME,
            NavDestinationKey.LIBRARY,
            NavDestinationKey.TOOLS,
            NavDestinationKey.SEARCH,
            NavDestinationKey.SETTINGS
        )
    )

    val FOCUSED_4 = NavBarLayoutPreset(
        id = "focused_4",
        label = "Focused 4",
        badge = null,
        description = "Home, Songs, Playlists & Search",
        visibleTabs = listOf(
            NavDestinationKey.HOME,
            NavDestinationKey.SONGS,
            NavDestinationKey.PLAYLISTS,
            NavDestinationKey.SEARCH
        )
    )

    val COLLECTOR = NavBarLayoutPreset(
        id = "collector",
        label = "Collector",
        badge = null,
        description = "Home, Albums, Artists, Files & Genres",
        visibleTabs = listOf(
            NavDestinationKey.HOME,
            NavDestinationKey.ALBUMS,
            NavDestinationKey.ARTISTS,
            NavDestinationKey.FILES,
            NavDestinationKey.GENRES
        )
    )

    val ALL: List<NavBarLayoutPreset> = listOf(
        MAIN,
        ESSENTIAL_3,
        CLASSIC_5,
        STUDIO_5,
        FOCUSED_4,
        COLLECTOR
    )

    fun activeOrNull(navOrder: List<NavDestinationKey>, hiddenNavItems: Set<NavDestinationKey>): NavBarLayoutPreset? =
        ALL.firstOrNull { it.matches(navOrder, hiddenNavItems) }
}

@Serializable
data class GeneratedSmartMix(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val artworkUri: String? = null,
    val fallbackContentUri: String? = null,
    val trackIds: List<Long> = emptyList()
)

@Serializable
enum class HomeSectionKey(val label: String) {
    CONTINUE_LISTENING("Continue Listening"),
    TOP_ARTISTS("Top Artists"),
    RECENTLY_PLAYED("Recently Played"),
    RECENTLY_ADDED("Recently Added"),
    MOST_PLAYED("Most Played"),
    FAVORITES("Favorite Tracks"),
    SUGGESTED_MIX("Local Discovery Mix"),
    UNFINISHED_ALBUMS("Unfinished Albums"),
    FORGOTTEN_GEMS("Forgotten Gems"),
    RECENT_PLAYLISTS("Playlists")
}

@Serializable
enum class LibraryTabKey(val label: String) {
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    BOOKMARKS("Bookmarks"),
    TOOLS("Tools"),
    FOLDERS("Files"),
    ALBUM_ARTISTS("Album Artists"),
    GENRES("Genres"),
    COMPOSERS("Composers"),
    YEARS("Years"),
    COLLECTIONS("Smart Views")
}

@Serializable
enum class SmartViewCategory(val label: String, val description: String) {
    RECENTLY_ADDED("Recently Added", "Tracks added in the last 30 days"),
    RECENTLY_PLAYED("Recently Played", "Latest listening sessions"),
    MOST_PLAYED("Most Played", "Highest play count in your library"),
    LEAST_PLAYED("Least Played", "Tracks rarely or never played"),
    FREQUENTLY_SKIPPED("Frequently Skipped", "Tracks skipped more than played"),
    FAVORITES("Favorites", "Hearted tracks"),
    UNRATED("Unrated Tracks", "Tracks with 0-star rating"),
    MISSING_ARTWORK("Missing Artwork", "Tracks without embedded or album cover"),
    MISSING_LYRICS("Missing Lyrics", "Tracks without synced or plain lyrics"),
    MISSING_METADATA("Incomplete Metadata", "Unknown artist, album, genre, or year"),
    DUPLICATES("Duplicate Candidates", "Matching title, artist, and duration"),
    LONGEST("Longest Tracks", "Extended mixes, live sets, and audiobooks"),
    SHORTEST("Shortest Tracks", "Interludes, intros, and short tracks"),
    HI_RES_LOSSLESS("Hi-Res & Lossless", "FLAC, ALAC, WAV, AIFF, or 24-bit+ audio"),
    SUSPICIOUS_DURATION("Needs Duration Repair", "Tracks with missing or suspicious durations")
}

@Serializable
enum class SortField(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    ALBUM_ARTIST("Album Artist"),
    DURATION("Duration"),
    FILE_SIZE("File Size"),
    DATE_ADDED("Date Added"),
    DATE_MODIFIED("Date Modified"),
    TRACK_NUMBER("Track Number"),
    DISC_NUMBER("Disc Number"),
    YEAR("Year"),
    GENRE("Genre"),
    PLAY_COUNT("Play Count"),
    LAST_PLAYED("Last Played"),
    RATING("Rating"),
    BPM("BPM"),
    BITRATE("Bitrate"),
    SAMPLE_RATE("Sample Rate"),
    SKIP_COUNT("Skip Count")
}

@Serializable
enum class SortDirection { ASC, DESC }

@Serializable
enum class CollectionSortOption(val label: String, val criterionLabel: String = label) {
    NAME_ASC("Name (A–Z)", "Name"),
    NAME_DESC("Name (Z–A)", "Name"),
    TRACK_COUNT_DESC("Most Tracks", "Track Count"),
    DURATION_DESC("Longest Duration", "Duration"),
    YEAR_DESC("Newest Year", "Year");

    fun canonical(): CollectionSortOption = if (this == NAME_DESC) NAME_ASC else this

    fun defaultDirection(): SortDirection = when (this) {
        NAME_ASC -> SortDirection.ASC
        NAME_DESC, TRACK_COUNT_DESC, DURATION_DESC, YEAR_DESC -> SortDirection.DESC
    }
}

@Serializable
data class LibraryFilter(
    val minDurationSec: Int? = null,
    val maxDurationSec: Int? = null,
    val artist: String? = null,
    val album: String? = null,
    val genre: String? = null,
    val year: Int? = null,
    val minRating: Int? = null,
    val folderPath: String? = null,
    val hasLyrics: Boolean? = null,
    val hasArtwork: Boolean? = null,
    val formats: Set<String> = emptySet()
) {
    val isActive: Boolean
        get() = minDurationSec != null || maxDurationSec != null || artist != null ||
            album != null || genre != null || year != null || minRating != null ||
            folderPath != null || hasLyrics != null || hasArtwork != null || formats.isNotEmpty()
}

@Serializable
enum class RepeatModeOption { OFF, ALL, ONE }

@Serializable
enum class RatingSystemMode(val label: String, val description: String) {
    HEARTS("Likes (Hearts)", "Show heart toggle across tracks, widgets, and Now Playing"),
    STARS("5-Star Rating", "Show 1 to 5 star ratings instead of hearts")
}

@Serializable
enum class LyricsStorageMode(val label: String) {
    APP_DATABASE("App Database"),
    EXTERNAL_LRC("External .lrc Sidecar"),
    EMBEDDED_TAG("Embedded Audio Tag")
}

// --- Smart Playlist Rules ---

@Serializable
enum class SmartCombinator(val label: String) { ALL("Match ALL (AND)"), ANY("Match ANY (OR)") }

@Serializable
enum class SmartField(val label: String, val kind: SmartFieldKind) {
    TITLE("Title", SmartFieldKind.TEXT),
    ARTIST("Artist", SmartFieldKind.TEXT),
    ALBUM("Album", SmartFieldKind.TEXT),
    ALBUM_ARTIST("Album Artist", SmartFieldKind.TEXT),
    GENRE("Genre", SmartFieldKind.TEXT),
    COMPOSER("Composer", SmartFieldKind.TEXT),
    CONDUCTOR("Conductor", SmartFieldKind.TEXT),
    GROUPING("Grouping / Mood", SmartFieldKind.TEXT),
    SUBTITLE("Subtitle / Mix", SmartFieldKind.TEXT),
    LANGUAGE("Language", SmartFieldKind.TEXT),
    MUSICAL_KEY("Musical Key", SmartFieldKind.TEXT),
    COMMENT("Comment Tag", SmartFieldKind.TEXT),
    RECORD_LABEL("Record Label", SmartFieldKind.TEXT),
    PUBLISHER("Publisher", SmartFieldKind.TEXT),
    ISRC("ISRC", SmartFieldKind.TEXT),
    COPYRIGHT("Copyright", SmartFieldKind.TEXT),
    ENCODER("Encoder", SmartFieldKind.TEXT),
    CUSTOM_TAGS("Custom Tags", SmartFieldKind.TEXT),
    FILE_NAME("File Name", SmartFieldKind.TEXT),
    FOLDER_NAME("Folder Name", SmartFieldKind.TEXT),
    FOLDER_PATH("Folder Path", SmartFieldKind.TEXT),
    FORMAT("Audio Format", SmartFieldKind.TEXT),
    CODEC("Audio Codec", SmartFieldKind.TEXT),
    LYRICS("Lyrics", SmartFieldKind.PRESENCE_BOOL),
    ARTWORK("Artwork", SmartFieldKind.PRESENCE_BOOL),
    HAS_REPLAY_GAIN("ReplayGain Tag", SmartFieldKind.PRESENCE_BOOL),
    HAS_CUSTOM_SPEED("Custom Playback Speed", SmartFieldKind.PRESENCE_BOOL),
    FAVORITE("Favorite", SmartFieldKind.BOOL),
    IS_COMPILATION("Compilation Album", SmartFieldKind.BOOL),
    IS_LOSSLESS("Lossless / Hi-Res", SmartFieldKind.BOOL),
    IN_PROGRESS("In Progress (Resumable)", SmartFieldKind.BOOL),
    PLAY_COUNT("Play Count", SmartFieldKind.NUMBER),
    SKIP_COUNT("Skip Count", SmartFieldKind.NUMBER),
    COMPLETION_PCT("Completion % (0-100)", SmartFieldKind.NUMBER),
    TOTAL_LISTEN_MIN("Listen Time (minutes)", SmartFieldKind.NUMBER),
    RATING("Rating (0-5)", SmartFieldKind.NUMBER),
    DURATION_SEC("Duration (seconds)", SmartFieldKind.NUMBER),
    FILE_SIZE_MB("File Size (MB)", SmartFieldKind.NUMBER),
    TRACK_NUMBER("Track Number", SmartFieldKind.NUMBER),
    DISC_NUMBER("Disc Number", SmartFieldKind.NUMBER),
    YEAR("Year", SmartFieldKind.NUMBER),
    BPM("BPM", SmartFieldKind.NUMBER),
    BITRATE("Bitrate (kbps)", SmartFieldKind.NUMBER),
    SAMPLE_RATE("Sample Rate (Hz)", SmartFieldKind.NUMBER),
    BIT_DEPTH("Bit Depth", SmartFieldKind.NUMBER),
    CHANNELS("Audio Channels", SmartFieldKind.NUMBER),
    DATE_ADDED_DAYS_AGO("Days Since Added", SmartFieldKind.NUMBER),
    DATE_MODIFIED_DAYS_AGO("Days Since Modified", SmartFieldKind.NUMBER),
    LAST_PLAYED_DAYS_AGO("Days Since Last Played", SmartFieldKind.NUMBER),
    HARMONIC_SEED("Harmonic Seed Track", SmartFieldKind.TEXT),
    PRIMARY_VIBE("Vibe Category", SmartFieldKind.TEXT),
    CAMELOT_KEY("Camelot Key", SmartFieldKind.TEXT),
    EFFECTIVE_BPM("Effective BPM (Est.)", SmartFieldKind.NUMBER),
    VIBE_ENERGY("Vibe Energy % (0-100)", SmartFieldKind.NUMBER),
    VIBE_VALENCE("Mood / Positivity % (0-100)", SmartFieldKind.NUMBER),
    VIBE_GROOVE("Groove % (0-100)", SmartFieldKind.NUMBER),
    VIBE_ACOUSTICNESS("Acousticness % (0-100)", SmartFieldKind.NUMBER),
    VIBE_NOCTURNAL("Late Night % (0-100)", SmartFieldKind.NUMBER)
}

@Serializable
enum class SmartFieldKind { TEXT, NUMBER, BOOL, PRESENCE_BOOL }

@Serializable
enum class SmartOperator(val label: String) {
    CONTAINS("contains"),
    NOT_CONTAINS("does not contain"),
    EQUALS("is"),
    NOT_EQUALS("is not"),
    STARTS_WITH("starts with"),
    ENDS_WITH("ends with"),
    IS_ANY_OF("is any of"),
    IS_NONE_OF("is none of"),
    GREATER_THAN("is greater than"),
    GREATER_EQUAL("is at least (>=)"),
    LESS_THAN("is less than"),
    LESS_EQUAL("is at most (<=)"),
    BETWEEN("is between"),
    IS_EMPTY("is empty / missing"),
    IS_NOT_EMPTY("is present"),
    IS_TRUE("is yes"),
    IS_FALSE("is no")
}

@Serializable
data class SmartCondition(
    val id: String,
    val field: SmartField,
    val operator: SmartOperator,
    val value: String = "",
    val secondValue: String = "",
    val exclude: Boolean = false
)

@Serializable
data class SmartRuleGroup(
    val id: String,
    val combinator: SmartCombinator = SmartCombinator.ALL,
    val conditions: List<SmartCondition> = emptyList(),
    val childGroups: List<SmartRuleGroup> = emptyList()
)

@Serializable
data class SmartSortSpec(
    val field: SortField = SortField.PLAY_COUNT,
    val direction: SortDirection = SortDirection.DESC
)

@Serializable
data class SmartPlaylistDefinition(
    val rootGroup: SmartRuleGroup = SmartRuleGroup(id = "root"),
    val sorts: List<SmartSortSpec> = listOf(SmartSortSpec(SortField.DATE_ADDED, SortDirection.DESC)),
    val maxResults: Int = 200
)

// --- LRC Lyrics Models ---

@Serializable
data class LrcWord(
    val timeMs: Long,
    val text: String
)

@Serializable
data class LrcLine(
    val id: String,
    val timeMs: Long?, // null for unsynced lines
    val text: String,
    val words: List<LrcWord> = emptyList()
)

@Serializable
data class ParsedLrc(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val offsetMs: Long = 0L,
    val lines: List<LrcLine> = emptyList(),
    val isSynced: Boolean = false
)

// --- Tag Editing & Metadata Providers ---

@Serializable
data class EditableTrackTags(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val albumArtist: String = "",
    val trackNumber: String = "",
    val totalTracks: String = "",
    val discNumber: String = "",
    val totalDiscs: String = "",
    val year: String = "",
    val releaseDate: String = "",
    val originalReleaseDate: String = "",
    val genre: String = "",
    val composer: String = "",
    val conductor: String = "",
    val comment: String = "",
    val lyrics: String = "",
    val copyright: String = "",
    val publisher: String = "",
    val recordLabel: String = "",
    val encoder: String = "",
    val bpm: String = "",
    val musicalKey: String = "",
    val isrc: String = "",
    val grouping: String = "",
    val subtitle: String = "",
    val language: String = "",
    val isCompilation: Boolean = false,
    val rating: Int = 0
)

@Serializable
enum class ProviderId(val displayName: String, val requiresKey: Boolean) {
    ITUNES("iTunes US Search", false),
    MUSICBRAINZ("MusicBrainz + Cover Art Archive", false),
    DEEZER("Deezer Public API", false),
    APPLE_MUSIC("Legacy (Unused)", true),
    DISCOGS("Discogs Database", true),
    ACOUSTID("AcoustID", true),
    LRCLIB("LRCLIB Lyrics", false),
    MUSIXMATCH("Musixmatch Lyrics", true)
}

@Serializable
data class MetadataCandidate(
    val provider: ProviderId,
    val externalId: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val albumArtist: String? = null,
    val genre: String? = null,
    val releaseDate: String? = null,
    val year: Int? = null,
    val trackNumber: Int? = null,
    val totalTracks: Int? = null,
    val discNumber: Int? = null,
    val durationMs: Long? = null,
    val isrc: String? = null,
    val recordLabel: String? = null,
    val artworkUrl: String? = null,
    val confidenceScore: Float = 0f
)

@Serializable
data class LyricsCandidate(
    val provider: ProviderId,
    val externalId: String,
    val trackName: String,
    val artistName: String,
    val albumName: String? = null,
    val durationSec: Int? = null,
    val instrumental: Boolean = false,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
    val confidenceScore: Float = 0f
)

@Serializable
enum class HomeShortcutKind {
    LAST_TRACK,
    LAST_PAGE,
    ACTION,
    ARTIST,
    ALBUM,
    PLAYLIST,
    SMART_PLAYLIST,
    FOLDER,
    GENRE,
    YEAR,
    MIX,
    TOOL
}

@Serializable
data class HomeShortcutItem(
    val id: String,
    val kind: HomeShortcutKind,
    val title: String,
    val targetKey: String,
    val extraMeta: String = "",
    val isPinned: Boolean = false,
    val useCount: Int = 0,
    val lastUsedAt: Long = 0L,
    val isRemoved: Boolean = false,
    val isUserAdded: Boolean = false
)

object HomeShortcutSorter {
    fun shortcutId(kind: HomeShortcutKind, targetKey: String): String = "${kind.name}:$targetKey"

    fun isProtectedShortcut(item: HomeShortcutItem): Boolean =
        item.kind == HomeShortcutKind.LAST_TRACK ||
            item.kind == HomeShortcutKind.LAST_PAGE ||
            (item.kind == HomeShortcutKind.TOOL && (item.targetKey == "harmony" || item.targetKey == "vibe_builder"))

    private fun protectedRank(item: HomeShortcutItem): Int = when {
        item.kind == HomeShortcutKind.LAST_PAGE -> 0
        item.kind == HomeShortcutKind.LAST_TRACK -> 1
        item.kind == HomeShortcutKind.TOOL && (item.targetKey == "harmony" || item.targetKey == "vibe_builder") -> 2
        else -> 3
    }

    fun builtInDefaults(): List<HomeShortcutItem> = listOf(
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.LAST_PAGE, "last_page"),
            kind = HomeShortcutKind.LAST_PAGE,
            title = "Recent Page",
            targetKey = "last_page"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.LAST_TRACK, "last_track"),
            kind = HomeShortcutKind.LAST_TRACK,
            title = "Current Track",
            targetKey = "last_track"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.TOOL, "harmony"),
            kind = HomeShortcutKind.TOOL,
            title = "Harmony",
            targetKey = "harmony"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.ACTION, "shuffle_albums"),
            kind = HomeShortcutKind.ACTION,
            title = "Shuffle Albums",
            targetKey = "shuffle_albums"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.ACTION, "lossless"),
            kind = HomeShortcutKind.ACTION,
            title = "Hi-Res / Lossless",
            targetKey = "lossless"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.ACTION, "unplayed"),
            kind = HomeShortcutKind.ACTION,
            title = "Unplayed",
            targetKey = "unplayed"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.ACTION, "shuffle_favorites"),
            kind = HomeShortcutKind.ACTION,
            title = "Shuffle Favorites",
            targetKey = "shuffle_favorites"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.ACTION, "smart_lists"),
            kind = HomeShortcutKind.ACTION,
            title = "Smart Lists",
            targetKey = "smart_lists"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.TOOL, "trimmer"),
            kind = HomeShortcutKind.TOOL,
            title = "Audio Trimmer",
            targetKey = "trimmer"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.TOOL, "merger"),
            kind = HomeShortcutKind.TOOL,
            title = "Audio Merger",
            targetKey = "merger"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.TOOL, "eq"),
            kind = HomeShortcutKind.TOOL,
            title = "Equalizer",
            targetKey = "eq"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.TOOL, "insights"),
            kind = HomeShortcutKind.TOOL,
            title = "Stats & Insights",
            targetKey = "insights"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.TOOL, "vocal_remover"),
            kind = HomeShortcutKind.TOOL,
            title = "Vocal Remover",
            targetKey = "vocal_remover"
        ),
        HomeShortcutItem(
            id = shortcutId(HomeShortcutKind.TOOL, "tools_hub"),
            kind = HomeShortcutKind.TOOL,
            title = "Library Tools",
            targetKey = "tools_hub"
        )
    )

    fun mergeWithDefaults(
        persisted: List<HomeShortcutItem>,
        dynamicItems: List<HomeShortcutItem> = emptyList()
    ): List<HomeShortcutItem> {
        val byId = LinkedHashMap<String, HomeShortcutItem>()
        persisted.forEach { item ->
            byId[item.id] = if (isProtectedShortcut(item) && item.isRemoved) item.copy(isRemoved = false) else item
        }

        val dynamicById = dynamicItems.associateBy { it.id }

        for (def in builtInDefaults()) {
            val existing = byId[def.id]
            val dyn = dynamicById[def.id]
            if (existing == null) {
                byId[def.id] = dyn ?: def
            } else if (dyn != null) {
                byId[def.id] = existing.copy(
                    title = dyn.title.ifBlank { existing.title },
                    extraMeta = dyn.extraMeta.ifBlank { existing.extraMeta },
                    isRemoved = if (isProtectedShortcut(existing)) false else existing.isRemoved
                )
            } else if (isProtectedShortcut(existing) && existing.isRemoved) {
                byId[def.id] = existing.copy(isRemoved = false)
            }
        }

        for (dyn in dynamicItems) {
            val existing = byId[dyn.id]
            if (existing == null) {
                byId[dyn.id] = if (isProtectedShortcut(dyn)) dyn.copy(isRemoved = false) else dyn
            } else {
                byId[dyn.id] = existing.copy(
                    title = dyn.title.ifBlank { existing.title },
                    extraMeta = dyn.extraMeta.ifBlank { existing.extraMeta },
                    isRemoved = if (isProtectedShortcut(existing)) false else existing.isRemoved
                )
            }
        }

        return byId.values.toList()
    }

    fun sortActiveShortcuts(
        items: List<HomeShortcutItem>,
        nowMs: Long = System.currentTimeMillis()
    ): List<HomeShortcutItem> {
        val defaultOrder = builtInDefaults().mapIndexed { index, it -> it.id to index }.toMap()
        return items
            .filter { !it.isRemoved || isProtectedShortcut(it) }
            .sortedWith(
                compareByDescending<HomeShortcutItem> { it.isPinned }
                    .thenBy { protectedRank(it) }
                    .thenByDescending { scoreShortcut(it, nowMs) }
                    .thenBy { defaultOrder[it.id] ?: Int.MAX_VALUE }
                    .thenBy { it.title.lowercase() }
            )
    }

    fun scoreShortcut(item: HomeShortcutItem, nowMs: Long = System.currentTimeMillis()): Double {
        val freqScore = item.useCount.coerceAtLeast(0) * 100.0
        val recencyScore = if (item.lastUsedAt > 0L && nowMs >= item.lastUsedAt) {
            val ageHours = (nowMs - item.lastUsedAt).toDouble() / (1000.0 * 60.0 * 60.0)
            (50.0 - ageHours * 0.5).coerceAtLeast(0.0)
        } else {
            0.0
        }
        val userAddedBoost = if (item.isUserAdded && item.useCount == 0) 25.0 else 0.0
        val contextBoost = when {
            item.kind == HomeShortcutKind.LAST_PAGE -> 13.0
            item.kind == HomeShortcutKind.LAST_TRACK -> 12.5
            item.kind == HomeShortcutKind.TOOL && (item.targetKey == "harmony" || item.targetKey == "vibe_builder") -> 12.0
            else -> 0.0
        }
        return freqScore + recencyScore + userAddedBoost + contextBoost
    }

    fun hasRemovedDefaults(persisted: List<HomeShortcutItem>): Boolean =
        persisted.any { it.isRemoved && !isProtectedShortcut(it) }
}

@Serializable
data class ReviewPeriodOption(
    val key: String,
    val label: String,
    val isYearly: Boolean,
    val eventCount: Int
)

@Serializable
data class ReviewRankedArtist(
    val artist: String,
    val playCount: Int,
    val listenMs: Long,
    val artworkUri: String? = null,
    val fallbackContentUri: String? = null
)

@Serializable
data class ReviewRankedAlbum(
    val album: String,
    val albumArtist: String,
    val playCount: Int,
    val listenMs: Long,
    val artworkUri: String? = null,
    val fallbackContentUri: String? = null
)

@Serializable
data class ReviewRankedTrack(
    val trackId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val playCount: Int,
    val listenMs: Long,
    val artworkUri: String? = null,
    val contentUri: String = ""
)

@Serializable
data class ReviewGenreStat(
    val genre: String,
    val playCount: Int,
    val listenMs: Long,
    val sharePercent: Float
)

@Serializable
data class ListeningReviewSummary(
    val periodKey: String,
    val periodLabel: String,
    val isYearly: Boolean,
    val totalListenMs: Long,
    val totalPlays: Int,
    val completionCount: Int,
    val skipCount: Int,
    val uniqueTracksCount: Int,
    val uniqueArtistsCount: Int,
    val uniqueAlbumsCount: Int,
    val activeDaysCount: Int,
    val peakDayLabel: String = "",
    val peakHourLabel: String = "",
    val personalityTitle: String = "",
    val personalitySubtitle: String = "",
    val topArtists: List<ReviewRankedArtist> = emptyList(),
    val topAlbums: List<ReviewRankedAlbum> = emptyList(),
    val topTracks: List<ReviewRankedTrack> = emptyList(),
    val topGenres: List<ReviewGenreStat> = emptyList(),
    val isFallbackAllTime: Boolean = false,
    val losslessPlaysCount: Int = 0,
    val losslessSharePercent: Float = 0f,
    val avgTrackDurationMs: Long = 0L,
    val dailyAvgListenMs: Long = 0L,
    val morningPlays: Int = 0,
    val afternoonPlays: Int = 0,
    val eveningPlays: Int = 0,
    val nightPlays: Int = 0,
    val topDecadeLabel: String = "",
    val funEquivalentLabel: String = "",
    val longestStreakDays: Int = 0
)

@Serializable
enum class PlayShuffleFabAction(val label: String, val description: String) {
    PLAY("Play in Order", "Start sequential playback from the top of the list"),
    SHUFFLE("Shuffle Play", "Shuffle the tracks and start playback"),
    PLAY_NEXT("Play Next", "Insert these tracks immediately after the current song"),
    ADD_TO_QUEUE("Add to Queue", "Append these tracks to the end of the active queue"),
    HIDDEN("Hidden", "Hide this floating action button")
}

@Serializable
enum class PlayShuffleFabPage(val label: String, val defaultAction: PlayShuffleFabAction) {
    HOME("Home", PlayShuffleFabAction.SHUFFLE),
    ARTIST("Artist", PlayShuffleFabAction.SHUFFLE),
    ALBUM("Album", PlayShuffleFabAction.SHUFFLE),
    PLAYLIST("Playlist", PlayShuffleFabAction.PLAY),
    MIXES("Mixes", PlayShuffleFabAction.PLAY)
}

@Serializable
enum class HomeCreateFabAction(val label: String, val description: String) {
    CREATE_PLAYLIST("Create Playlist", "Open the playlist creator dialog"),
    CREATE_SMART_PLAYLIST("Create Smart Playlist", "Open the dynamic smart rule builder"),
    HIDDEN("Hidden", "Hide the + button on Home")
}

@Serializable
enum class SearchFabAction(val label: String, val description: String) {
    SMART_SEARCH("Smart Search Filter", "Open the professional Smart Search filter studio"),
    SHUFFLE_MATCHES("Shuffle Matches / Library", "Shuffle currently matched songs or your whole library"),
    CLEAR_SEARCH("Clear Search Query", "Reset the active search query text"),
    HIDDEN("Hidden", "Hide the search filter floating button")
}
