package com.example.data.lyrics

import com.example.core.model.LrcLine
import com.example.core.model.LyricsCandidate
import com.example.core.model.LyricsStorageMode
import com.example.core.model.ParsedLrc
import com.example.data.db.TrackDao
import com.example.data.db.TrackEntity
import com.example.data.preferences.AppSettingsSnapshot
import com.example.data.tagger.TagEditorEngine
import com.example.player.PlaybackProgressState
import com.example.player.PlaybackUiState
import com.example.player.PlayerConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LyricsTimelineSnapshot(
    val activeLineIndex: Int = -1,
    val activeLine: LrcLine? = null,
    val nextLine: LrcLine? = null,
    val activeWordIndex: Int = -1,
    val lineProgress: Float = 0f
)

data class KaraokeCountdown(
    val secondsRemaining: Int,
    val nextLineTimeMs: Long,
    val nextLinePreview: String,
    val isIntro: Boolean
)

data class KaraokeTokenProgress(
    val text: String,
    val fillFraction: Float,
    val isCurrent: Boolean
)

data class LyricsSyncState(
    val trackId: Long? = null,
    val trackTitle: String = "",
    val trackArtist: String = "",
    val rawLrc: String = "",
    val plainText: String = "",
    val parsed: ParsedLrc = ParsedLrc(),
    val lines: List<LrcLine> = emptyList(),
    val isSynced: Boolean = false,
    val activeLineIndex: Int = -1,
    val activeLine: LrcLine? = null,
    val nextLine: LrcLine? = null,
    val activeWordIndex: Int = -1,
    val lineProgress: Float = 0f,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlayingForTrack: Boolean = false,
    val manualScrollPaused: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

private data class LoadedLyricsBuffer(
    val trackId: Long? = null,
    val trackTitle: String = "",
    val trackArtist: String = "",
    val rawLrc: String = "",
    val plainText: String = "",
    val parsed: ParsedLrc = ParsedLrc(),
    val lines: List<LrcLine> = emptyList(),
    val isSynced: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class LyricsSyncEngine(
    private val playerConnection: PlayerConnection,
    private val lyricsRepository: LyricsRepository,
    private val trackDao: TrackDao,
    private val tagEditorEngine: TagEditorEngine,
    private val externalScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) {
    private val buffer = MutableStateFlow(LoadedLyricsBuffer())
    private val manualScrollPaused = MutableStateFlow(false)

    val state: StateFlow<LyricsSyncState> = combine(
        buffer,
        playerConnection.uiState,
        playerConnection.progressState,
        manualScrollPaused
    ) { buf, ui, prog, scrollPaused ->
        val playingSameTrack = ui.currentTrack?.id != null && ui.currentTrack.id == buf.trackId
        val effectivePos = if (playingSameTrack) prog.positionMs else 0L
        val effectiveDur = if (playingSameTrack) prog.durationMs else (ui.currentTrack?.durationMs ?: 0L)
        val isSynced = buf.isSynced

        val snap = if (playingSameTrack && isSynced) {
            computeActiveState(buf.lines, effectivePos, effectiveDur)
        } else {
            LyricsTimelineSnapshot()
        }

        LyricsSyncState(
            trackId = buf.trackId,
            trackTitle = buf.trackTitle,
            trackArtist = buf.trackArtist,
            rawLrc = buf.rawLrc,
            plainText = buf.plainText,
            parsed = buf.parsed,
            lines = buf.lines,
            isSynced = isSynced,
            activeLineIndex = snap.activeLineIndex,
            activeLine = snap.activeLine,
            nextLine = snap.nextLine,
            activeWordIndex = snap.activeWordIndex,
            lineProgress = snap.lineProgress,
            positionMs = effectivePos,
            durationMs = effectiveDur,
            isPlayingForTrack = playingSameTrack && ui.isPlaying,
            manualScrollPaused = scrollPaused,
            isLoading = buf.isLoading,
            errorMessage = buf.errorMessage
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(externalScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000L), LyricsSyncState())

    init {
        externalScope.launch {
            playerConnection.uiState
                .map { it.currentTrack }
                .distinctUntilChanged { a, b -> a?.id == b?.id }
                .collect { track ->
                    if (track != null && buffer.value.trackId != track.id) {
                        loadForTrack(track)
                    } else if (track == null && buffer.value.trackId == null) {
                        buffer.value = LoadedLyricsBuffer()
                    }
                }
        }
    }

    suspend fun loadForTrackId(trackId: Long): LoadedLyricsResult {
        val track = trackDao.getTrackById(trackId)
        if (track == null) {
            buffer.value = LoadedLyricsBuffer(trackId = trackId, errorMessage = "Track not found.")
            return LoadedLyricsResult(null, emptyList(), "")
        }
        return loadForTrack(track)
    }

    suspend fun loadForTrack(track: TrackEntity): LoadedLyricsResult {
        buffer.value = LoadedLyricsBuffer(
            trackId = track.id,
            trackTitle = track.title,
            trackArtist = track.artist,
            isLoading = true
        )
        manualScrollPaused.value = false
        return runCatching {
            val resolvedEntity = withContext(Dispatchers.IO) {
                var entity = lyricsRepository.loadBestLocalLyrics(track, null)
                if (entity == null) {
                    val tagRead = tagEditorEngine.readTagsFromTrack(track)
                    val embedded = tagRead?.tags?.lyrics
                    if (!embedded.isNullOrBlank()) {
                        if (!track.hasLyrics) {
                            runCatching { trackDao.setHasLyrics(track.id, true) }
                        }
                        entity = lyricsRepository.loadBestLocalLyrics(track, embedded)
                    }
                }
                entity
            }
            val entity = resolvedEntity
            if (entity != null) {
                val (raw, parsed) = LrcParser.resolvePreferredParsed(entity.syncedLrc, entity.plainLyrics)
                val plain = if (parsed.isSynced) {
                    parsed.lines.joinToString("\n") { it.text }
                } else {
                    entity.plainLyrics.ifBlank { parsed.lines.joinToString("\n") { it.text } }
                }
                buffer.value = LoadedLyricsBuffer(
                    trackId = track.id,
                    trackTitle = track.title,
                    trackArtist = track.artist,
                    rawLrc = raw,
                    plainText = plain,
                    parsed = parsed,
                    lines = parsed.lines,
                    isSynced = parsed.lines.any { it.timeMs != null },
                    isLoading = false
                )
                LoadedLyricsResult(track, parsed.lines, plain)
            } else {
                buffer.value = LoadedLyricsBuffer(
                    trackId = track.id,
                    trackTitle = track.title,
                    trackArtist = track.artist,
                    isLoading = false
                )
                LoadedLyricsResult(track, emptyList(), "")
            }
        }.getOrElse { err ->
            buffer.value = LoadedLyricsBuffer(
                trackId = track.id,
                trackTitle = track.title,
                trackArtist = track.artist,
                isLoading = false,
                errorMessage = err.localizedMessage ?: "Failed to read lyrics."
            )
            LoadedLyricsResult(track, emptyList(), "")
        }
    }

    fun loadRawLrc(rawLrc: String, track: TrackEntity? = null) {
        val parsed = LrcParser.parse(rawLrc)
        val plain = parsed.lines.joinToString("\n") { it.text }
        buffer.value = buffer.value.copy(
            trackId = track?.id ?: buffer.value.trackId,
            trackTitle = track?.title ?: buffer.value.trackTitle,
            trackArtist = track?.artist ?: buffer.value.trackArtist,
            rawLrc = rawLrc,
            plainText = plain,
            parsed = parsed,
            lines = parsed.lines,
            isSynced = parsed.lines.any { it.timeMs != null },
            isLoading = false,
            errorMessage = null
        )
        manualScrollPaused.value = false
    }

    fun updateLines(lines: List<LrcLine>, plainText: String? = null) {
        val current = buffer.value
        val serialized = LrcParser.serialize(lines, current.trackTitle.ifBlank { null }, current.trackArtist.ifBlank { null })
        val synced = lines.any { it.timeMs != null }
        val parsed = ParsedLrc(
            title = current.parsed.title ?: current.trackTitle.ifBlank { null },
            artist = current.parsed.artist ?: current.trackArtist.ifBlank { null },
            album = current.parsed.album,
            offsetMs = current.parsed.offsetMs,
            lines = lines,
            isSynced = synced
        )
        buffer.value = current.copy(
            rawLrc = serialized,
            plainText = plainText ?: lines.joinToString("\n") { it.text },
            parsed = parsed,
            lines = lines,
            isSynced = synced,
            errorMessage = null
        )
    }

    fun stampLine(index: Int, positionMs: Long): Int {
        val lines = buffer.value.lines.toMutableList()
        if (index !in lines.indices) return index
        lines[index] = lines[index].copy(timeMs = positionMs.coerceAtLeast(0L))
        updateLines(lines)
        return (index + 1).coerceAtMost(lines.lastIndex)
    }

    fun shiftOffset(deltaMs: Long) {
        updateLines(LrcParser.shiftAllTimestamps(buffer.value.lines, deltaMs))
    }

    fun addEmptyLine(): Int {
        val next = buffer.value.lines + LrcLine(LrcParser.nextLineId(), null, "")
        updateLines(next)
        return next.lastIndex
    }

    fun seekToLine(line: LrcLine, track: TrackEntity?) {
        val tMs = line.timeMs ?: return
        val currentId = playerConnection.uiState.value.currentTrack?.id
        if (currentId == (track?.id ?: buffer.value.trackId)) {
            playerConnection.seekTo(tMs)
        } else if (track != null) {
            playerConnection.playTracks(listOf(track), 0)
            playerConnection.seekTo(tMs)
        }
        manualScrollPaused.value = false
    }

    fun pauseAutoScroll() {
        manualScrollPaused.value = true
    }

    fun resumeAutoScroll() {
        manualScrollPaused.value = false
    }

    suspend fun saveForTrack(
        track: TrackEntity,
        linesToSave: List<LrcLine>,
        plainText: String,
        storageMode: LyricsStorageMode,
        userEdited: Boolean = true,
        source: String = "user_editor"
    ): Boolean = saveForTrackWithOutcome(
        track = track,
        linesToSave = linesToSave,
        plainText = plainText,
        storageMode = storageMode,
        userEdited = userEdited,
        source = source
    ) is com.example.data.tagger.TagWriteOutcome.Success

    suspend fun saveForTrackWithOutcome(
        track: TrackEntity,
        linesToSave: List<LrcLine>,
        plainText: String,
        storageMode: LyricsStorageMode,
        userEdited: Boolean = true,
        source: String = "user_editor"
    ): com.example.data.tagger.TagWriteOutcome {
        val serialized = LrcParser.serialize(linesToSave, track.title, track.artist, track.album)
        val parsed = LrcParser.parse(serialized)
        val synced = if (parsed.isSynced) serialized else ""
        var lastWriteOutcome: com.example.data.tagger.TagWriteOutcome =
            com.example.data.tagger.TagWriteOutcome.Success(track.id, "Lyrics saved.")
        val ok = lyricsRepository.saveLyrics(
            track = track,
            plainLyrics = plainText,
            syncedLrc = synced,
            source = source,
            storageMode = storageMode,
            userEdited = userEdited,
            writeEmbeddedCallback = { trk, content ->
                val existing = tagEditorEngine.readTagsFromTrack(trk)?.tags
                    ?: com.example.core.model.EditableTrackTags(title = trk.title, artist = trk.artist, album = trk.album)
                val outcome = tagEditorEngine.writeSingleTrackTags(trk, existing.copy(lyrics = content))
                lastWriteOutcome = outcome
                outcome is com.example.data.tagger.TagWriteOutcome.Success
            }
        )
        if (ok && buffer.value.trackId == track.id) {
            updateLines(parsed.lines.ifEmpty { linesToSave }, plainText)
        }
        return if (ok) {
            com.example.data.tagger.TagWriteOutcome.Success(track.id, "Lyrics saved.")
        } else if (lastWriteOutcome !is com.example.data.tagger.TagWriteOutcome.Success) {
            lastWriteOutcome
        } else {
            com.example.data.tagger.TagWriteOutcome.Failure(
                track.id,
                "Could not write lyrics file. Check storage write permission."
            )
        }
    }

    suspend fun applyCandidate(
        track: TrackEntity,
        candidate: LyricsCandidate,
        storageMode: LyricsStorageMode,
        settings: AppSettingsSnapshot
    ): ParsedLrc = applyCandidateWithOutcome(track, candidate, storageMode, settings).first

    suspend fun applyCandidateWithOutcome(
        track: TrackEntity,
        candidate: LyricsCandidate,
        storageMode: LyricsStorageMode,
        settings: AppSettingsSnapshot
    ): Pair<ParsedLrc, com.example.data.tagger.TagWriteOutcome?> {
        val (_, parsed) = LrcParser.resolvePreferredParsed(candidate.syncedLyrics, candidate.plainLyrics)
        val plain = if (parsed.isSynced) {
            parsed.lines.joinToString("\n") { it.text }
        } else {
            candidate.plainLyrics ?: parsed.lines.joinToString("\n") { it.text }
        }
        updateLines(parsed.lines, plain)
        val saveOutcome = if (settings.lyricsAutoSave) {
            saveForTrackWithOutcome(
                track = track,
                linesToSave = parsed.lines,
                plainText = plain,
                storageMode = storageMode,
                userEdited = false,
                source = candidate.provider.name
            )
        } else null
        return parsed to saveOutcome
    }

    data class LoadedLyricsResult(
        val track: TrackEntity?,
        val lines: List<LrcLine>,
        val plainText: String
    )

    companion object {
        fun computeActiveState(
            lines: List<LrcLine>,
            positionMs: Long,
            durationMs: Long
        ): LyricsTimelineSnapshot {
            if (lines.isEmpty()) return LyricsTimelineSnapshot()
            val idx = LrcParser.findActiveLineIndex(lines, positionMs)
            if (idx < 0) {
                var firstTimed: LrcLine? = null
                for (i in lines.indices) {
                    val candidate = lines[i]
                    if (candidate.timeMs != null) {
                        firstTimed = candidate
                        break
                    }
                }
                return LyricsTimelineSnapshot(
                    activeLineIndex = -1,
                    activeLine = null,
                    nextLine = firstTimed
                )
            }
            val currentLine = lines[idx]
            var nextLine: LrcLine? = null
            for (i in (idx + 1) until lines.size) {
                val candidate = lines[i]
                if (candidate.timeMs != null) {
                    nextLine = candidate
                    break
                }
            }
            val startMs = currentLine.timeMs ?: 0L
            val endMs = nextLine?.timeMs ?: durationMs.takeIf { it > startMs } ?: (startMs + 4000L)
            val span = (endMs - startMs).coerceAtLeast(1L)
            val progress = ((positionMs - startMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
            val activeWordIdx = if (currentLine.words.isNotEmpty()) {
                currentLine.words.indexOfLast { it.timeMs <= positionMs }
            } else -1
            return LyricsTimelineSnapshot(
                activeLineIndex = idx,
                activeLine = currentLine,
                nextLine = nextLine,
                activeWordIndex = activeWordIdx,
                lineProgress = progress
            )
        }

        fun computeSmartVocalCountdown(
            lines: List<LrcLine>,
            activeLineIndex: Int,
            positionMs: Long
        ): KaraokeCountdown? {
            if (lines.isEmpty() || positionMs < 0L) return null
            if (activeLineIndex < 0) {
                val firstSung = lines.firstOrNull { it.timeMs != null && it.text.isNotBlank() } ?: return null
                val targetMs = firstSung.timeMs ?: return null
                if (targetMs < 2_500L) return null
                val remainingMs = targetMs - positionMs
                if (remainingMs in 1L..4_000L) {
                    val sec = ((remainingMs + 999L) / 1000L).toInt().coerceIn(1, 4)
                    return KaraokeCountdown(
                        secondsRemaining = sec,
                        nextLineTimeMs = targetMs,
                        nextLinePreview = firstSung.text.trim(),
                        isIntro = true
                    )
                }
                return null
            }

            val currentLine = lines.getOrNull(activeLineIndex) ?: return null
            val currentStartMs = currentLine.timeMs ?: return null
            val nextSung = lines.drop(activeLineIndex + 1)
                .firstOrNull { it.timeMs != null && it.text.isNotBlank() } ?: return null
            val nextTimeMs = nextSung.timeMs ?: return null
            val gapMs = nextTimeMs - currentStartMs
            val isInstrumentalMarker = currentLine.text.isBlank() || currentLine.text.trim() == "♪"
            val minBreakMs = if (isInstrumentalMarker) 3_500L else 7_500L
            if (gapMs < minBreakMs) return null

            val elapsedSinceLineStart = positionMs - currentStartMs
            val readyForCue = isInstrumentalMarker || elapsedSinceLineStart >= 3_800L
            if (!readyForCue) return null

            val remainingMs = nextTimeMs - positionMs
            if (remainingMs in 1L..4_000L) {
                val sec = ((remainingMs + 999L) / 1000L).toInt().coerceIn(1, 4)
                return KaraokeCountdown(
                    secondsRemaining = sec,
                    nextLineTimeMs = nextTimeMs,
                    nextLinePreview = nextSung.text.trim(),
                    isIntro = false
                )
            }
            return null
        }

        private class CachedSweepTokens(
            val tokens: List<String>,
            val weights: FloatArray,
            val isBlankFlags: BooleanArray,
            val totalWeight: Float
        )

        private val sweepTokenCache = java.util.Collections.synchronizedMap(
            object : LinkedHashMap<String, CachedSweepTokens>(256, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedSweepTokens>?): Boolean {
                    return size > 512
                }
            }
        )

        private fun getCachedSweepTokens(text: String): CachedSweepTokens {
            if (text.length <= 256) {
                sweepTokenCache[text]?.let { return it }
            }
            val tokens = splitPreservingWhitespace(text)
            val weights = FloatArray(tokens.size)
            val blanks = BooleanArray(tokens.size)
            var sum = 0f
            for (i in 0 until tokens.size) {
                val tok = tokens[i]
                val blank = tok.isBlank()
                blanks[i] = blank
                val w = if (blank) 0.35f else tok.length.toFloat().coerceAtLeast(1f)
                weights[i] = w
                sum += w
            }
            val entry = CachedSweepTokens(
                tokens = tokens,
                weights = weights,
                isBlankFlags = blanks,
                totalWeight = sum.coerceAtLeast(1f)
            )
            if (text.length <= 256) {
                sweepTokenCache[text] = entry
            }
            return entry
        }

        fun computeSmartWordSweep(
            line: LrcLine,
            nextLineTimeMs: Long?,
            trackDurationMs: Long,
            positionMs: Long
        ): List<KaraokeTokenProgress> {
            val startMs = line.timeMs ?: 0L
            val rawEndMs = nextLineTimeMs ?: trackDurationMs.takeIf { it > startMs } ?: (startMs + 4_000L)
            val spanMs = (rawEndMs - startMs).coerceAtLeast(350L)

            val words = line.words
            if (words.isNotEmpty()) {
                val count = words.size
                val out = ArrayList<KaraokeTokenProgress>(count)
                for (idx in 0 until count) {
                    val w = words[idx]
                    val wStart = w.timeMs
                    val wEnd = if (idx + 1 < count) {
                        words[idx + 1].timeMs.coerceAtLeast(wStart + 80L)
                    } else {
                        rawEndMs.coerceAtLeast(wStart + 250L)
                    }
                    val wSpan = (wEnd - wStart).coerceAtLeast(80L)
                    val fill = ((positionMs - wStart).toFloat() / wSpan.toFloat()).coerceIn(0f, 1f)
                    val isCurrent = positionMs in wStart until wEnd
                    out.add(
                        KaraokeTokenProgress(
                            text = w.text,
                            fillFraction = fill,
                            isCurrent = isCurrent
                        )
                    )
                }
                return out
            }

            val text = line.text
            if (text.isEmpty()) return emptyList()
            // Cap effective singing window so long instrumental tails finish sweeping naturally within ~5.2s max
            val estimatedVocalSpanMs = spanMs.coerceAtMost(maxOf(1_600L, text.length * 115L).coerceAtMost(5_500L))
            val overallProgress = ((positionMs - startMs).toFloat() / estimatedVocalSpanMs.toFloat()).coerceIn(0f, 1f)

            val cached = getCachedSweepTokens(text)
            val tokens = cached.tokens
            val weights = cached.weights
            val blanks = cached.isBlankFlags
            val targetWeight = overallProgress * cached.totalWeight
            val out = ArrayList<KaraokeTokenProgress>(tokens.size)

            var cursorWeight = 0f
            for (i in 0 until tokens.size) {
                val weight = weights[i]
                val endWeight = cursorWeight + weight
                val fill = ((targetWeight - cursorWeight) / weight).coerceIn(0f, 1f)
                val isCurrent = !blanks[i] && targetWeight >= cursorWeight && targetWeight <= endWeight
                cursorWeight = endWeight
                out.add(
                    KaraokeTokenProgress(
                        text = tokens[i],
                        fillFraction = fill,
                        isCurrent = isCurrent
                    )
                )
            }
            return out
        }

        private fun splitPreservingWhitespace(text: String): List<String> {
            val result = ArrayList<String>(12)
            var i = 0
            val len = text.length
            while (i < len) {
                val isSpace = text[i].isWhitespace()
                val start = i
                i++
                while (i < len && text[i].isWhitespace() == isSpace) {
                    i++
                }
                result.add(text.substring(start, i))
            }
            return result
        }
    }
}
