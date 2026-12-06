package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Checkbox
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.ExtendedFloatingActionButton
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LocalMinimumInteractiveComponentEnforcement
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.model.LrcLine
import com.example.data.db.TrackEntity
import com.example.data.lyrics.LrcParser
import com.example.player.PlaybackProgressState
import com.example.ui.components.DragReorderHandle
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.SelectAllMiniFab
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.dragReorderItem
import com.example.ui.components.rememberDragReorderListState
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
import com.example.ui.theme.cadenceFabElevation
import com.example.ui.theme.cadenceSurfaceElevation
import com.example.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal object LyricsEditorOps {
    private val lineTagPrefixRegex = Regex("^(\\[\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?])+\\s*")
    private val metaTagLineRegex = Regex("^\\[(ti|ar|al|by|offset|re|ve):.*]$", RegexOption.IGNORE_CASE)
    private val inlineWordTagRegex = Regex("<\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?>")
    private val sectionHeaderRegex = Regex("^(\\[[^\\]]+]|\\([^)]*(verse|chorus|bridge|intro|outro|hook|pre-?chorus|refrain)[^)]*\\)|---.*)$", RegexOption.IGNORE_CASE)

    fun isSectionHeader(text: String): Boolean {
        val t = text.trim()
        return t.isNotEmpty() && sectionHeaderRegex.matches(t)
    }

    /**
     * Converts edited plain text into [LrcLine]s while preserving existing timestamps for
     * untouched lines (sequential FIFO matching per normalized lyric line). Newly duplicated
     * lines receive `timeMs = null` so they are ready to re-stamp without colliding.
     */
    fun mergePlainTextPreservingTimestamps(
        plainText: String,
        existingLines: List<LrcLine>
    ): List<LrcLine> {
        val fresh = LrcParser.fromPlainLines(plainText)
        if (existingLines.isEmpty()) return fresh

        val timedByNormalized = HashMap<String, ArrayDeque<Long>>()
        for (line in existingLines) {
            val tMs = line.timeMs ?: continue
            val norm = line.text.trim().lowercase()
            if (norm.isEmpty()) continue
            timedByNormalized.getOrPut(norm) { ArrayDeque() }.addLast(tMs)
        }
        if (timedByNormalized.isEmpty()) return fresh

        return fresh.map { line ->
            val norm = line.text.trim().lowercase()
            val queue = if (norm.isNotEmpty()) timedByNormalized[norm] else null
            val matchedTime = if (queue != null && queue.isNotEmpty()) queue.removeFirst() else null
            if (matchedTime != null) line.copy(timeMs = matchedTime) else line
        }
    }

    /**
     * Finds the stanza/verse around [anchorIndex], bounded by blank lines or section headers.
     */
    fun findVerseRange(lines: List<LrcLine>, anchorIndex: Int): Set<Int> {
        return findVerseRangeStrings(lines.map { it.text }, anchorIndex)
    }

    fun findVerseRangeStrings(lines: List<String>, anchorIndex: Int): Set<Int> {
        if (lines.isEmpty() || anchorIndex !in lines.indices) return emptySet()
        if (lines[anchorIndex].isBlank()) {
            var s = anchorIndex
            while (s > 0 && lines[s - 1].isBlank()) s--
            var e = anchorIndex
            while (e < lines.lastIndex && lines[e + 1].isBlank()) e++
            return (s..e).toSet()
        }
        var start = anchorIndex
        while (start > 0 && lines[start - 1].isNotBlank()) {
            if (isSectionHeader(lines[start]) && start < anchorIndex) break
            start--
            if (isSectionHeader(lines[start])) break
        }
        var end = anchorIndex
        while (end < lines.lastIndex && lines[end + 1].isNotBlank()) {
            if (isSectionHeader(lines[end + 1])) break
            end++
        }
        return (start..end).toSet()
    }

    fun duplicateSelectedLines(
        lines: List<LrcLine>,
        selectedIndices: Set<Int>,
        clearTimestamps: Boolean = true
    ): Pair<List<LrcLine>, Set<Int>> {
        val sorted = selectedIndices.filter { it in lines.indices }.sorted()
        if (sorted.isEmpty()) return lines to emptySet()
        val insertAt = sorted.last() + 1
        val copies = sorted.map { idx ->
            val src = lines[idx]
            src.copy(
                id = LrcParser.nextLineId(),
                timeMs = if (clearTimestamps) null else src.timeMs,
                words = if (clearTimestamps) emptyList() else src.words
            )
        }
        val out = lines.toMutableList()
        out.addAll(insertAt, copies)
        val newSelection = (insertAt until (insertAt + copies.size)).toSet()
        return out to newSelection
    }

    fun moveSelectedLines(
        lines: List<LrcLine>,
        selectedIndices: Set<Int>,
        delta: Int
    ): Pair<List<LrcLine>, Set<Int>> {
        if (lines.size < 2 || selectedIndices.isEmpty() || delta == 0) {
            return lines to selectedIndices
        }
        val out = lines.toMutableList()
        val sel = selectedIndices.filter { it in out.indices }.toMutableSet()
        if (sel.isEmpty()) return lines to emptySet()

        if (delta < 0) {
            for (i in 1 until out.size) {
                if (i in sel && (i - 1) !in sel) {
                    val tmp = out[i - 1]
                    out[i - 1] = out[i]
                    out[i] = tmp
                    sel.remove(i)
                    sel.add(i - 1)
                }
            }
        } else {
            for (i in (out.size - 2) downTo 0) {
                if (i in sel && (i + 1) !in sel) {
                    val tmp = out[i + 1]
                    out[i + 1] = out[i]
                    out[i] = tmp
                    sel.remove(i)
                    sel.add(i + 1)
                }
            }
        }
        return out to sel
    }

    fun moveLine(
        lines: List<LrcLine>,
        fromIndex: Int,
        toIndex: Int
    ): List<LrcLine> {
        if (fromIndex !in lines.indices || toIndex !in lines.indices || fromIndex == toIndex) {
            return lines
        }
        val out = lines.toMutableList()
        val item = out.removeAt(fromIndex)
        out.add(toIndex, item)
        return out
    }

    fun insertLineRelative(
        lines: List<LrcLine>,
        anchorIndex: Int,
        after: Boolean,
        text: String = ""
    ): Pair<List<LrcLine>, Int> {
        val newLine = LrcLine(id = LrcParser.nextLineId(), timeMs = null, text = text)
        if (lines.isEmpty()) return listOf(newLine) to 0
        val clamped = anchorIndex.coerceIn(0, lines.lastIndex)
        val insertIdx = if (after) clamped + 1 else clamped
        val out = lines.toMutableList()
        out.add(insertIdx, newLine)
        return out to insertIdx
    }

    fun splitLine(lines: List<LrcLine>, index: Int): Pair<List<LrcLine>, Int> {
        if (index !in lines.indices) return lines to index
        val src = lines[index]
        val trimmed = src.text.trim()
        if (trimmed.length < 2) return lines to index

        val mid = trimmed.length / 2
        val candidates = listOf(" / ", ", ", "; ")
        var splitAt = -1
        for (sep in candidates) {
            val left = trimmed.lastIndexOf(sep, mid)
            val right = trimmed.indexOf(sep, mid)
            val pick = listOf(left, right)
                .filter { it > 0 && it < trimmed.length - sep.length }
                .minByOrNull { kotlin.math.abs(it - mid) }
            if (pick != null) {
                splitAt = pick + sep.length
                break
            }
        }
        if (splitAt <= 0) {
            val leftSpace = trimmed.lastIndexOf(' ', mid)
            val rightSpace = trimmed.indexOf(' ', mid)
            splitAt = listOf(leftSpace, rightSpace)
                .filter { it > 0 && it < trimmed.lastIndex }
                .minByOrNull { kotlin.math.abs(it - mid) }
                ?: mid
        }

        val firstPart = trimmed.substring(0, splitAt).trim()
        val secondPart = trimmed.substring(splitAt).trim()
        if (firstPart.isEmpty() || secondPart.isEmpty()) return lines to index

        val out = lines.toMutableList()
        out[index] = src.copy(text = firstPart, words = emptyList())
        out.add(index + 1, LrcLine(id = LrcParser.nextLineId(), timeMs = null, text = secondPart))
        return out to index
    }

    fun mergeLineWithNext(lines: List<LrcLine>, index: Int): Pair<List<LrcLine>, Int> {
        if (index < 0 || index >= lines.lastIndex) return lines to index
        val first = lines[index]
        val second = lines[index + 1]
        val joined = listOf(first.text.trim(), second.text.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        val out = lines.toMutableList()
        out[index] = first.copy(
            timeMs = first.timeMs ?: second.timeMs,
            text = joined,
            words = emptyList()
        )
        out.removeAt(index + 1)
        return out to index
    }

    fun mergeSelectedLines(
        lines: List<LrcLine>,
        selectedIndices: Set<Int>
    ): Pair<List<LrcLine>, Set<Int>> {
        val sorted = selectedIndices.filter { it in lines.indices }.sorted()
        if (sorted.size < 2) return lines to selectedIndices
        val firstIdx = sorted.first()
        val combinedText = sorted
            .map { lines[it].text.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        val firstTime = sorted.firstNotNullOfOrNull { lines[it].timeMs }
        val toRemove = sorted.drop(1).toSet()
        val out = ArrayList<LrcLine>(lines.size - toRemove.size)
        for (i in lines.indices) {
            when {
                i == firstIdx -> out.add(
                    lines[i].copy(timeMs = firstTime, text = combinedText, words = emptyList())
                )
                i !in toRemove -> out.add(lines[i])
            }
        }
        return out to setOf(firstIdx)
    }

    fun shiftSelectedTimestamps(
        lines: List<LrcLine>,
        selectedIndices: Set<Int>,
        deltaMs: Long
    ): List<LrcLine> {
        if (selectedIndices.isEmpty()) return lines
        return lines.mapIndexed { idx, line ->
            if (idx in selectedIndices && line.timeMs != null) {
                line.copy(timeMs = (line.timeMs + deltaMs).coerceAtLeast(0L))
            } else {
                line
            }
        }
    }

    fun clearSelectedTimestamps(
        lines: List<LrcLine>,
        selectedIndices: Set<Int>
    ): List<LrcLine> {
        if (selectedIndices.isEmpty()) return lines
        return lines.mapIndexed { idx, line ->
            if (idx in selectedIndices) line.copy(timeMs = null, words = emptyList()) else line
        }
    }

    fun deleteSelectedLines(
        lines: List<LrcLine>,
        selectedIndices: Set<Int>
    ): Pair<List<LrcLine>, Int> {
        val valid = selectedIndices.filter { it in lines.indices }.toSet()
        if (valid.isEmpty()) return lines to 0
        val out = lines.filterIndexed { idx, _ -> idx !in valid }
        val firstRemoved = valid.min()
        val nextFocus = firstRemoved.coerceIn(0, (out.size - 1).coerceAtLeast(0))
        return out to nextFocus
    }

    fun sortLinesByTimestamp(lines: List<LrcLine>): List<LrcLine> {
        return lines.sortedWith(compareBy(nullsLast()) { it.timeMs })
    }

    fun stripTimestampsAndCleanPlainText(text: String): String {
        val rawLines = text.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        val out = ArrayList<String>(rawLines.size)
        var consecutiveBlanks = 0
        for (raw in rawLines) {
            val trimmedRight = raw.trimEnd()
            if (metaTagLineRegex.matches(trimmedRight.trim())) continue
            val stripped = trimmedRight
                .replace(lineTagPrefixRegex, "")
                .replace(inlineWordTagRegex, "")
                .trim()
            if (stripped.isEmpty()) {
                if (out.isNotEmpty() && consecutiveBlanks == 0) {
                    out.add("")
                }
                consecutiveBlanks++
            } else {
                consecutiveBlanks = 0
                out.add(stripped)
            }
        }
        while (out.isNotEmpty() && out.last().isEmpty()) {
            out.removeAt(out.lastIndex)
        }
        return out.joinToString("\n")
    }

    fun smartCapitalizeLines(text: String): String {
        return text.split('\n').joinToString("\n") { line ->
            val firstLetterIdx = line.indexOfFirst { it.isLetter() }
            if (firstLetterIdx < 0) {
                line
            } else {
                buildString(line.length) {
                    append(line, 0, firstLetterIdx)
                    append(line[firstLetterIdx].uppercaseChar())
                    if (firstLetterIdx + 1 < line.length) {
                        append(line, firstLetterIdx + 1, line.length)
                    }
                }
            }
        }
    }

    /**
     * Duplicates the user's selected text in place, or when no text is selected, duplicates
     * the verse/stanza containing the cursor (or the current line if the lyrics form one large block).
     */
    fun duplicatePlainSelectionOrVerse(value: TextFieldValue): Pair<TextFieldValue, Boolean> {
        val raw = value.text
        if (raw.isBlank()) return value to false
        val selStart = value.selection.min.coerceIn(0, raw.length)
        val selEnd = value.selection.max.coerceIn(0, raw.length)

        if (selStart < selEnd) {
            val selectedText = raw.substring(selStart, selEnd)
            val prefixBreak = if (!selectedText.startsWith("\n") &&
                (selEnd == raw.length || raw.getOrNull(selEnd) == '\n' || raw.getOrNull(selStart - 1) == '\n')
            ) "\n" else ""
            val insertPayload = prefixBreak + selectedText
            val updated = raw.substring(0, selEnd) + insertPayload + raw.substring(selEnd)
            val newStart = selEnd + prefixBreak.length
            val newEnd = newStart + selectedText.length
            return TextFieldValue(updated, TextRange(newStart, newEnd)) to true
        }

        val lines = raw.replace("\r\n", "\n").replace('\r', '\n').split('\n')
        var cursorLine = 0
        var acc = 0
        for (i in lines.indices) {
            val lineEndOffset = acc + lines[i].length
            if (selStart <= lineEndOffset || i == lines.lastIndex) {
                cursorLine = i
                break
            }
            acc = lineEndOffset + 1
        }

        val hasBlankSeparators = lines.any { it.isBlank() }
        val range = if (hasBlankSeparators || lines.size <= 8) {
            findVerseRangeStrings(lines, cursorLine)
        } else {
            setOf(cursorLine)
        }
        val sorted = range.sorted()
        if (sorted.isEmpty()) return value to false
        val verseText = sorted.joinToString("\n") { lines[it] }
        val insertAfterLine = sorted.last()
        val before = lines.subList(0, insertAfterLine + 1)
        val after = lines.subList(insertAfterLine + 1, lines.size)
        val separator = if (sorted.size > 1 || hasBlankSeparators) listOf("") else emptyList()
        val merged = buildList {
            addAll(before)
            addAll(separator)
            addAll(verseText.split('\n'))
            addAll(after)
        }
        val newText = merged.joinToString("\n")
        val prefixLineCount = before.size + separator.size
        var offset = 0
        for (i in 0 until prefixLineCount) {
            offset += merged[i].length + 1
        }
        val dupEnd = (offset + verseText.length).coerceAtMost(newText.length)
        return TextFieldValue(newText, TextRange(offset, dupEnd)) to (sorted.size > 1)
    }

    fun duplicateSelectedStrings(
        lines: List<String>,
        selectedIndices: Set<Int>
    ): Pair<List<String>, Set<Int>> {
        val sorted = selectedIndices.filter { it in lines.indices }.sorted()
        if (sorted.isEmpty()) return lines to emptySet()
        val insertBase = sorted.last() + 1
        val copied = sorted.map { lines[it] }
        val hasBlankNeed = sorted.size > 1 && lines.getOrNull(sorted.last())?.isNotBlank() == true
        val out = lines.toMutableList()
        var actualInsertStart = insertBase
        if (hasBlankNeed) {
            out.add(insertBase, "")
            actualInsertStart = insertBase + 1
        }
        out.addAll(actualInsertStart, copied)
        val newSel = (actualInsertStart until (actualInsertStart + copied.size)).toSet()
        return out to newSel
    }

    fun moveSelectedStrings(
        lines: List<String>,
        selectedIndices: Set<Int>,
        delta: Int
    ): Pair<List<String>, Set<Int>> {
        if (lines.size < 2 || selectedIndices.isEmpty() || delta == 0) {
            return lines to selectedIndices
        }
        val out = lines.toMutableList()
        val sel = selectedIndices.filter { it in out.indices }.toMutableSet()
        if (delta < 0) {
            for (i in 1 until out.size) {
                if (i in sel && (i - 1) !in sel) {
                    val tmp = out[i - 1]
                    out[i - 1] = out[i]
                    out[i] = tmp
                    sel.remove(i)
                    sel.add(i - 1)
                }
            }
        } else {
            for (i in (out.size - 2) downTo 0) {
                if (i in sel && (i + 1) !in sel) {
                    val tmp = out[i + 1]
                    out[i + 1] = out[i]
                    out[i] = tmp
                    sel.remove(i)
                    sel.add(i + 1)
                }
            }
        }
        return out to sel
    }

    fun mergeSelectedStrings(
        lines: List<String>,
        selectedIndices: Set<Int>
    ): Pair<List<String>, Set<Int>> {
        val sorted = selectedIndices.filter { it in lines.indices }.sorted()
        if (sorted.size < 2) return lines to selectedIndices
        val firstIdx = sorted.first()
        val combined = sorted.map { lines[it].trim() }.filter { it.isNotEmpty() }.joinToString(" ")
        val remove = sorted.drop(1).toSet()
        val out = ArrayList<String>(lines.size - remove.size)
        for (i in lines.indices) {
            when {
                i == firstIdx -> out.add(combined)
                i !in remove -> out.add(lines[i])
            }
        }
        return out to setOf(firstIdx)
    }

    fun deleteSelectedStrings(
        lines: List<String>,
        selectedIndices: Set<Int>
    ): List<String> {
        val valid = selectedIndices.filter { it in lines.indices }.toSet()
        if (valid.isEmpty()) return lines
        return lines.filterIndexed { idx, _ -> idx !in valid }
    }
}

private class UndoRedoHistory<T>(private val maxEntries: Int = 40) {
    private val undoStack = mutableStateListOf<T>()
    private val redoStack = mutableStateListOf<T>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun push(snapshot: T) {
        if (undoStack.lastOrNull() == snapshot) return
        undoStack.add(snapshot)
        if (undoStack.size > maxEntries) {
            undoStack.removeAt(0)
        }
        redoStack.clear()
    }

    fun undo(current: T): T? {
        if (undoStack.isEmpty()) return null
        val prev = undoStack.removeAt(undoStack.lastIndex)
        redoStack.add(current)
        return prev
    }

    fun redo(current: T): T? {
        if (redoStack.isEmpty()) return null
        val next = redoStack.removeAt(redoStack.lastIndex)
        undoStack.add(current)
        return next
    }

    fun clear() {
        undoStack.clear()
        redoStack.clear()
    }
}

@Composable
internal fun PlainLyricsEditorContent(
    trackId: Long,
    plainDraft: String,
    onPlainDraftChange: (String) -> Unit,
    onSyncToTimeline: (String) -> Unit,
    onSaveLyrics: () -> Unit,
    onShowMessage: (String) -> Unit,
    progressFlow: StateFlow<PlaybackProgressState>? = null,
    isCurrentPlayingTrack: Boolean = false,
    isPlaying: Boolean = false,
    isBufferingForActiveTrack: Boolean = false,
    onTogglePlayPause: (() -> Unit)? = null,
    onSeekBy: ((Long) -> Unit)? = null
) {
    val context = LocalContext.current
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current

    val history = remember(trackId) { UndoRedoHistory<String>() }

    var textFieldValue by remember(trackId) { mutableStateOf(TextFieldValue(plainDraft)) }
    var lastCommittedSnapshot by remember(trackId) { mutableStateOf(plainDraft) }
    LaunchedEffect(plainDraft) {
        if (plainDraft != textFieldValue.text) {
            val sel = textFieldValue.selection
            textFieldValue = TextFieldValue(
                text = plainDraft,
                selection = TextRange(
                    sel.start.coerceIn(0, plainDraft.length),
                    sel.end.coerceIn(0, plainDraft.length)
                )
            )
        }
    }

    // Debounced snapshot while typing freely so Undo reverts sensible editing chunks
    LaunchedEffect(plainDraft) {
        if (plainDraft != lastCommittedSnapshot) {
            delay(850L)
            if (plainDraft != lastCommittedSnapshot) {
                history.push(lastCommittedSnapshot)
                lastCommittedSnapshot = plainDraft
            }
        }
    }

    fun applyPlainTransform(next: String, recordUndo: Boolean = true) {
        if (recordUndo && plainDraft != next) {
            history.push(plainDraft)
            lastCommittedSnapshot = next
        }
        onPlainDraftChange(next)
    }

    fun undoPlain() {
        val prev = history.undo(plainDraft) ?: return
        lastCommittedSnapshot = prev
        onPlainDraftChange(prev)
    }

    fun redoPlain() {
        val next = history.redo(plainDraft) ?: return
        lastCommittedSnapshot = next
        onPlainDraftChange(next)
    }

    val stringLines = remember(plainDraft) { plainDraft.split('\n') }
    val nonEmptyCount = remember(stringLines) { stringLines.count { it.isNotBlank() } }
    val sectionCount = remember(stringLines) {
        var count = 0
        for (i in stringLines.indices) {
            if (stringLines[i].isNotBlank() && (i == 0 || stringLines[i - 1].isBlank())) {
                count++
            }
        }
        count
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Studio Toolbar
        Surface(color = ext.elevatedSurface, elevation = cadenceSurfaceElevation(2.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CadenceSpacing.md, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (progressFlow != null) {
                            LyricsSyncTimestampText(progressFlow = progressFlow)
                        }
                        Text(
                            text = "$nonEmptyCount lines • $sectionCount sections",
                            style = MaterialTheme.typography.caption.tabular(),
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { undoPlain() },
                        enabled = history.canUndo,
                        modifier = Modifier.size(36.dp).testTag("plain_undo_btn")
                    ) {
                        Icon(
                            AppIcons.Undo,
                            contentDescription = "Undo",
                            tint = if (history.canUndo) MaterialTheme.colors.onSurface else ext.subtleText.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { redoPlain() },
                        enabled = history.canRedo,
                        modifier = Modifier.size(36.dp).testTag("plain_redo_btn")
                    ) {
                        Icon(
                            AppIcons.Redo,
                            contentDescription = "Redo",
                            tint = if (history.canRedo) MaterialTheme.colors.onSurface else ext.subtleText.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (onTogglePlayPause != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = CadenceSpacing.md, end = CadenceSpacing.md, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val plainPlayActive = isPlaying && isCurrentPlayingTrack
                        Button(
                            onClick = onTogglePlayPause,
                            shape = MaterialTheme.shapes.small,
                            elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                backgroundColor = if (plainPlayActive) ext.primaryContainer else MaterialTheme.colors.primary,
                                contentColor = if (plainPlayActive) ext.onPrimaryContainer else MaterialTheme.colors.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("plain_play_pause_btn")
                        ) {
                            if (isBufferingForActiveTrack && isCurrentPlayingTrack) {
                                CircularProgressIndicator(
                                    color = if (plainPlayActive) ext.onPrimaryContainer else MaterialTheme.colors.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (plainPlayActive) AppIcons.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (plainPlayActive) "Pause Track" else "Play Track",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel(if (plainPlayActive) "PAUSE" else "PLAY TRACK")
                        }
                        if (onSeekBy != null) {
                            OutlinedButton(
                                onClick = { onSeekBy(-5000L) },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Icon(AppIcons.Replay5, contentDescription = "Back 5s", modifier = Modifier.size(16.dp))
                            }
                            OutlinedButton(
                                onClick = { onSeekBy(5000L) },
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Icon(AppIcons.Forward5, contentDescription = "Forward 5s", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = CadenceSpacing.md, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorCompactActionChip(
                        label = if (textFieldValue.selection.length > 0) "Dup Selection" else "Dup Verse",
                        icon = AppIcons.ContentCopy,
                        highlighted = true,
                        onClick = {
                            val (nextVal, wasVerse) = LyricsEditorOps.duplicatePlainSelectionOrVerse(textFieldValue)
                            if (nextVal.text != textFieldValue.text) {
                                history.push(plainDraft)
                                lastCommittedSnapshot = nextVal.text
                                textFieldValue = nextVal
                                onPlainDraftChange(nextVal.text)
                                onShowMessage(if (wasVerse) "Verse duplicated below." else "Duplicated selection.")
                            }
                        },
                        modifier = Modifier.testTag("plain_dup_verse_btn")
                    )
                    EditorCompactActionChip(
                        label = "+ ♪ Break",
                        icon = AppIcons.MusicNote,
                        onClick = {
                            val cur = textFieldValue
                            val pos = cur.selection.max.coerceIn(0, cur.text.length)
                            val prefix = if (pos > 0 && cur.text[pos - 1] != '\n') "\n♪\n" else "♪\n"
                            val nextText = cur.text.substring(0, pos) + prefix + cur.text.substring(pos)
                            val newCursor = pos + prefix.length
                            applyPlainTransform(nextText)
                            textFieldValue = TextFieldValue(nextText, TextRange(newCursor))
                        }
                    )
                    EditorCompactActionChip(
                        label = "Paste",
                        icon = AppIcons.ContentPaste,
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clipText = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                            if (clipText.isNullOrBlank()) {
                                onShowMessage("Clipboard is empty.")
                            } else {
                                val cur = textFieldValue
                                val s = cur.selection.min.coerceIn(0, cur.text.length)
                                val e = cur.selection.max.coerceIn(0, cur.text.length)
                                val nextText = cur.text.substring(0, s) + clipText + cur.text.substring(e)
                                applyPlainTransform(nextText)
                                textFieldValue = TextFieldValue(nextText, TextRange(s + clipText.length))
                            }
                        }
                    )
                    EditorCompactActionChip(
                        label = "Clean Tags",
                        icon = AppIcons.AutoFixHigh,
                        onClick = {
                            val cleaned = LyricsEditorOps.stripTimestampsAndCleanPlainText(plainDraft)
                            if (cleaned != plainDraft) {
                                applyPlainTransform(cleaned)
                                onShowMessage("Stripped LRC timestamps & cleaned spacing.")
                            } else {
                                onShowMessage("Lyrics are already clean.")
                            }
                        }
                    )
                    EditorCompactActionChip(
                        label = "Capitalize",
                        icon = AppIcons.TextFields,
                        onClick = {
                            val capped = LyricsEditorOps.smartCapitalizeLines(plainDraft)
                            if (capped != plainDraft) {
                                applyPlainTransform(capped)
                                onShowMessage("Capitalized line starts.")
                            }
                        }
                    )
                }
            }
        }

        // Raw Text Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg, vertical = CadenceSpacing.sm)
        ) {
            OutlinedTextField(
                value = textFieldValue,
                onValueChange = { nextVal ->
                    textFieldValue = nextVal
                    if (nextVal.text != plainDraft) {
                        onPlainDraftChange(nextVal.text)
                    }
                },
                label = { Text("Paste or write lyrics (blank line separates verses)") },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Bottom CTA Bar
        Surface(color = MaterialTheme.colors.surface, elevation = cadenceSurfaceElevation(4.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg, vertical = CadenceSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    OutlinedButton(
                        onClick = { onSyncToTimeline(plainDraft) },
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AppIcons.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        SingleLineButtonLabel("SYNC TIMELINE", style = MaterialTheme.typography.button)
                    }
                    Button(
                        onClick = onSaveLyrics,
                        shape = MaterialTheme.shapes.small,
                        elevation = cadenceButtonElevation(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        SingleLineButtonLabel("SAVE LYRICS", style = MaterialTheme.typography.button)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Composable
internal fun TimelineSyncEditorContent(
    trackId: Long,
    track: TrackEntity?,
    lines: List<LrcLine>,
    selectedLineIdx: Int,
    onSelectedLineIdxChange: (Int) -> Unit,
    activeLineIdx: Int,
    isCurrentPlayingTrack: Boolean,
    isPlaying: Boolean,
    isBufferingForActiveTrack: Boolean,
    syncListState: LazyListState,
    progressFlow: StateFlow<PlaybackProgressState>,
    onTogglePlayPause: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSeekToLine: (LrcLine) -> Unit,
    onUpdateLines: (List<LrcLine>) -> Unit,
    onStampFocusedLine: (Int, Long) -> Int,
    onShiftAll: (Long) -> Unit,
    onSaveLyrics: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    val gesturePrefs = LocalGesturePrefs.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val history = remember(trackId) { UndoRedoHistory<List<LrcLine>>() }
    var lastTextEditLineId by remember(trackId) { mutableStateOf<String?>(null) }
    var multiSelectedIndices by remember(trackId) { mutableStateOf<Set<Int>>(emptySet()) }
    val multiSelectMode = multiSelectedIndices.isNotEmpty()
    var headerMenuOpen by remember { mutableStateOf(false) }

    // Track drag baseline so one drag-reorder gesture equals one Undo step
    var dragUndoBaseline by remember(trackId) { mutableStateOf<List<LrcLine>?>(null) }
    val focusRequesters = remember(trackId) { mutableMapOf<String, FocusRequester>() }
    var pendingFocusRequestLineId by remember(trackId) { mutableStateOf<String?>(null) }

    BackHandler(enabled = multiSelectMode) {
        multiSelectedIndices = emptySet()
    }

    LaunchedEffect(lines.size) {
        if (multiSelectedIndices.any { it !in lines.indices }) {
            multiSelectedIndices = multiSelectedIndices.filter { it in lines.indices }.toSet()
        }
        val validIds = lines.mapTo(HashSet(lines.size)) { it.id }
        focusRequesters.keys.retainAll(validIds)
    }

    // Smoothly scroll to the focused line and ensure the tools strip below it fits cleanly in viewport
    LaunchedEffect(selectedLineIdx, lines.size, multiSelectMode) {
        if (multiSelectMode || selectedLineIdx !in lines.indices) return@LaunchedEffect
        val info = syncListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == selectedLineIdx }
        val startOffset = syncListState.layoutInfo.viewportStartOffset
        val endOffset = syncListState.layoutInfo.viewportEndOffset
        if (info == null) {
            syncListState.animateScrollToItem((selectedLineIdx - 1).coerceAtLeast(0))
        } else if (info.offset < startOffset + 8) {
            syncListState.animateScrollToItem(selectedLineIdx)
        } else if (info.offset + info.size > endOffset - 16) {
            syncListState.animateScrollToItem((selectedLineIdx - 1).coerceAtLeast(0))
        }
        // Re-check after focused tools expand underneath so the tool strip isn't clipped below fold
        delay(60L)
        val expandedInfo = syncListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == selectedLineIdx }
        val updatedEnd = syncListState.layoutInfo.viewportEndOffset
        if (expandedInfo != null && expandedInfo.offset + expandedInfo.size > updatedEnd - 12) {
            val neededDelta = (expandedInfo.offset + expandedInfo.size) - (updatedEnd - 12)
            if (neededDelta > 0) {
                syncListState.animateScrollToItem(selectedLineIdx)
            }
        }
    }

    LaunchedEffect(pendingFocusRequestLineId, lines.size) {
        val targetId = pendingFocusRequestLineId ?: return@LaunchedEffect
        delay(40L)
        runCatching { focusRequesters[targetId]?.requestFocus() }
        pendingFocusRequestLineId = null
    }

    fun mutateLines(
        nextLines: List<LrcLine>,
        nextSelectedFocus: Int = selectedLineIdx,
        nextMultiSelection: Set<Int> = multiSelectedIndices,
        recordUndo: Boolean = true,
        requestTextFocus: Boolean = false
    ) {
        if (recordUndo && nextLines != lines) {
            history.push(lines)
            lastTextEditLineId = null
        }
        onUpdateLines(nextLines)
        if (nextLines.isNotEmpty()) {
            val clamped = nextSelectedFocus.coerceIn(0, nextLines.lastIndex)
            onSelectedLineIdxChange(clamped)
            if (requestTextFocus) {
                pendingFocusRequestLineId = nextLines[clamped].id
            }
        } else {
            onSelectedLineIdxChange(0)
        }
        multiSelectedIndices = nextMultiSelection.filter { it in nextLines.indices }.toSet()
    }

    fun undoSync() {
        val prev = history.undo(lines) ?: return
        lastTextEditLineId = null
        onUpdateLines(prev)
        onSelectedLineIdxChange(selectedLineIdx.coerceIn(0, (prev.size - 1).coerceAtLeast(0)))
        multiSelectedIndices = multiSelectedIndices.filter { it in prev.indices }.toSet()
    }

    fun redoSync() {
        val next = history.redo(lines) ?: return
        lastTextEditLineId = null
        onUpdateLines(next)
        onSelectedLineIdxChange(selectedLineIdx.coerceIn(0, (next.size - 1).coerceAtLeast(0)))
        multiSelectedIndices = multiSelectedIndices.filter { it in next.indices }.toSet()
    }

    fun toggleMultiSelection(idx: Int) {
        multiSelectedIndices = if (idx in multiSelectedIndices) {
            multiSelectedIndices - idx
        } else {
            multiSelectedIndices + idx
        }
    }

    fun selectVerseAt(anchorIdx: Int) {
        if (lines.isEmpty()) return
        val verse = LyricsEditorOps.findVerseRange(lines, anchorIdx.coerceIn(0, lines.lastIndex))
        if (verse.isNotEmpty()) {
            multiSelectedIndices = verse
            onShowMessage("Selected verse (${verse.size} lines).")
        }
    }

    fun focusLine(idx: Int, requestInputFocus: Boolean = true) {
        if (idx !in lines.indices) return
        onSelectedLineIdxChange(idx)
        val line = lines[idx]
        if (requestInputFocus) {
            pendingFocusRequestLineId = line.id
        }
    }

    val reorderState = rememberDragReorderListState(
        listState = syncListState,
        itemKeys = { lines.map { it.id } },
        onMove = { fromIdx, toIdx ->
            if (fromIdx in lines.indices && toIdx in lines.indices && fromIdx != toIdx) {
                if (dragUndoBaseline == null) {
                    dragUndoBaseline = lines
                }
                val focusedId = lines.getOrNull(selectedLineIdx)?.id
                val selectedIds = multiSelectedIndices.mapNotNull { lines.getOrNull(it)?.id }.toSet()
                val reordered = LyricsEditorOps.moveLine(lines, fromIdx, toIdx)
                onUpdateLines(reordered)
                if (focusedId != null) {
                    val newFocus = reordered.indexOfFirst { it.id == focusedId }
                    if (newFocus >= 0) onSelectedLineIdxChange(newFocus)
                }
                if (selectedIds.isNotEmpty()) {
                    multiSelectedIndices = reordered.indices.filter { reordered[it].id in selectedIds }.toSet()
                }
            }
        },
        onDragEnd = {
            dragUndoBaseline?.let { baseline ->
                if (baseline != lines) {
                    history.push(baseline)
                    lastTextEditLineId = null
                }
            }
            dragUndoBaseline = null
        }
    )

    val nonEmptyCount = remember(lines) { lines.count { it.text.isNotBlank() } }
    val syncedCount = remember(lines) { lines.count { it.timeMs != null } }
    val stanzaIndices = remember(lines) {
        val map = HashMap<Int, Pair<Int, Int>>() // startLineIdx -> (sectionNum, lineCount)
        var sec = 0
        var i = 0
        while (i < lines.size) {
            if (lines[i].text.isNotBlank()) {
                sec++
                val start = i
                var count = 0
                while (i < lines.size && lines[i].text.isNotBlank()) {
                    count++
                    i++
                }
                map[start] = sec to count
            } else {
                i++
            }
        }
        map
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Studio Transport & Sync Header
        Surface(color = ext.elevatedSurface, elevation = cadenceSurfaceElevation(2.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Row 1: Clock + Sync stats + Undo/Redo + Tools Menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CadenceSpacing.md, vertical = CadenceSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        LyricsSyncTimestampText(progressFlow = progressFlow)
                        Text(
                            text = "$syncedCount/$nonEmptyCount synced • ${stanzaIndices.size} sections",
                            style = MaterialTheme.typography.overline.tabular(),
                            color = ext.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { undoSync() },
                            enabled = history.canUndo,
                            modifier = Modifier.size(36.dp).testTag("sync_undo_btn")
                        ) {
                            Icon(
                                AppIcons.Undo,
                                contentDescription = "Undo",
                                tint = if (history.canUndo) MaterialTheme.colors.onSurface else ext.subtleText.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { redoSync() },
                            enabled = history.canRedo,
                            modifier = Modifier.size(36.dp).testTag("sync_redo_btn")
                        ) {
                            Icon(
                                AppIcons.Redo,
                                contentDescription = "Redo",
                                tint = if (history.canRedo) MaterialTheme.colors.onSurface else ext.subtleText.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { headerMenuOpen = true },
                                modifier = Modifier.size(36.dp).testTag("sync_tools_menu_btn")
                            ) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Sync Tools", modifier = Modifier.size(20.dp))
                            }
                            DropdownMenu(expanded = headerMenuOpen, onDismissRequest = { headerMenuOpen = false }) {
                                DropdownMenuItem(
                                    enabled = lines.isNotEmpty(),
                                    onClick = {
                                        headerMenuOpen = false
                                        selectVerseAt(selectedLineIdx)
                                    }
                                ) { Text("Select Current Verse") }
                                DropdownMenuItem(
                                    enabled = lines.isNotEmpty(),
                                    onClick = {
                                        headerMenuOpen = false
                                        val unsynced = lines.indices.filter {
                                            lines[it].timeMs == null && lines[it].text.isNotBlank()
                                        }.toSet()
                                        if (unsynced.isEmpty()) {
                                            onShowMessage("All lyric lines are already synced.")
                                        } else {
                                            multiSelectedIndices = unsynced
                                        }
                                    }
                                ) { Text("Select All Unsynced") }
                                DropdownMenuItem(
                                    enabled = lines.isNotEmpty(),
                                    onClick = {
                                        headerMenuOpen = false
                                        multiSelectedIndices = lines.indices.toSet()
                                    }
                                ) { Text("Select All Lines") }
                                Divider()
                                DropdownMenuItem(
                                    enabled = syncedCount > 0,
                                    onClick = {
                                        headerMenuOpen = false
                                        history.push(lines)
                                        onShiftAll(-500L)
                                        onShowMessage("Shifted all lines -0.5s")
                                    }
                                ) { Text("Shift All Timestamps -0.5s") }
                                DropdownMenuItem(
                                    enabled = syncedCount > 0,
                                    onClick = {
                                        headerMenuOpen = false
                                        history.push(lines)
                                        onShiftAll(500L)
                                        onShowMessage("Shifted all lines +0.5s")
                                    }
                                ) { Text("Shift All Timestamps +0.5s") }
                                DropdownMenuItem(
                                    enabled = lines.size > 1,
                                    onClick = {
                                        headerMenuOpen = false
                                        mutateLines(LyricsEditorOps.sortLinesByTimestamp(lines), nextSelectedFocus = 0)
                                        onShowMessage("Sorted timeline by timestamp.")
                                    }
                                ) { Text("Sort Lines by Timestamp") }
                                DropdownMenuItem(
                                    enabled = syncedCount > 0,
                                    onClick = {
                                        headerMenuOpen = false
                                        mutateLines(
                                            LyricsEditorOps.clearSelectedTimestamps(lines, lines.indices.toSet())
                                        )
                                        onShowMessage("Cleared all timestamps.")
                                    }
                                ) { Text("Clear All Timestamps") }
                            }
                        }
                    }
                }

                // Row 2: AudioTrimmer-style Player Transport Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CadenceSpacing.md, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val syncPlayActive = isPlaying && isCurrentPlayingTrack
                    Button(
                        onClick = onTogglePlayPause,
                        shape = MaterialTheme.shapes.small,
                        elevation = ButtonDefaults.elevation(0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = if (syncPlayActive) ext.primaryContainer else MaterialTheme.colors.primary,
                            contentColor = if (syncPlayActive) ext.onPrimaryContainer else MaterialTheme.colors.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("sync_play_pause_btn")
                    ) {
                        if (isBufferingForActiveTrack && isCurrentPlayingTrack) {
                            CircularProgressIndicator(
                                color = if (syncPlayActive) ext.onPrimaryContainer else MaterialTheme.colors.onPrimary,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier
                                    .size(18.dp)
                                    .testTag("lyrics_play_buffering_spinner")
                            )
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel("BUFFERING…")
                        } else {
                            Icon(
                                imageVector = if (syncPlayActive) AppIcons.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (syncPlayActive) "Pause Track" else "Play Track",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel(if (syncPlayActive) "PAUSE" else "PLAY TRACK")
                        }
                    }
                    OutlinedButton(
                        onClick = { onSeekBy(-5000L) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(AppIcons.Replay5, contentDescription = "Back 5s", modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = { onSeekBy(5000L) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(AppIcons.Forward5, contentDescription = "Forward 5s", modifier = Modifier.size(16.dp))
                    }
                }

                // Row 3: Primary Stamp, Add, Save
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CadenceSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            if (lines.isNotEmpty()) {
                                history.push(lines)
                                lastTextEditLineId = null
                                val idx = selectedLineIdx.coerceIn(0, lines.lastIndex)
                                val nextIdx = onStampFocusedLine(idx, progressFlow.value.positionMs)
                                onSelectedLineIdxChange(nextIdx)
                            }
                        },
                        shape = MaterialTheme.shapes.small,
                        elevation = cadenceButtonElevation(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f).testTag("stamp_time_button")
                    ) {
                        Icon(AppIcons.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        SingleLineButtonLabel(
                            text = if (lines.isEmpty()) "ADD LINE TO STAMP" else "STAMP #${selectedLineIdx + 1} & NEXT",
                            style = MaterialTheme.typography.caption
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val (next, insertedIdx) = LyricsEditorOps.insertLineRelative(
                                lines = lines,
                                anchorIndex = selectedLineIdx,
                                after = true,
                                text = ""
                            )
                            mutateLines(next, nextSelectedFocus = insertedIdx, requestTextFocus = true)
                        },
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("sync_add_line_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Insert line below", modifier = Modifier.size(18.dp))
                    }
                    Button(
                        onClick = onSaveLyrics,
                        shape = MaterialTheme.shapes.small,
                        elevation = cadenceButtonElevation(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("sync_save_btn")
                    ) {
                        Icon(AppIcons.Save, contentDescription = "Save LRC", modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(Modifier.height(6.dp))
                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                // Row 3: Verses & Sync Utility Strip OR Multi-Select Batch Action Strip (drag handles replace Up/Down)
                if (multiSelectMode) {
                    Surface(color = ext.primaryContainer.copy(alpha = 0.72f), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = CadenceSpacing.md, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${multiSelectedIndices.size} sel",
                                style = MaterialTheme.typography.caption.tabular().copy(fontWeight = FontWeight.Bold),
                                color = ext.onPrimaryContainer,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                            EditorCompactActionChip(
                                label = "Verse",
                                icon = AppIcons.SelectAll,
                                onClick = { selectVerseAt(multiSelectedIndices.minOrNull() ?: selectedLineIdx) },
                                modifier = Modifier.testTag("sync_batch_verse_btn")
                            )
                            EditorCompactActionChip(
                                label = "Duplicate",
                                icon = AppIcons.ContentCopy,
                                highlighted = true,
                                onClick = {
                                    val (next, newSel) = LyricsEditorOps.duplicateSelectedLines(
                                        lines = lines,
                                        selectedIndices = multiSelectedIndices,
                                        clearTimestamps = true
                                    )
                                    val focus = newSel.minOrNull() ?: selectedLineIdx
                                    mutateLines(next, nextSelectedFocus = focus, nextMultiSelection = newSel)
                                    onShowMessage("Duplicated ${newSel.size} line(s) ready to stamp.")
                                },
                                modifier = Modifier.testTag("sync_batch_dup_btn")
                            )
                            EditorCompactActionChip(
                                label = "-0.1s",
                                onClick = {
                                    mutateLines(LyricsEditorOps.shiftSelectedTimestamps(lines, multiSelectedIndices, -100L))
                                }
                            )
                            EditorCompactActionChip(
                                label = "+0.1s",
                                onClick = {
                                    mutateLines(LyricsEditorOps.shiftSelectedTimestamps(lines, multiSelectedIndices, 100L))
                                }
                            )
                            if (multiSelectedIndices.size >= 2) {
                                EditorCompactActionChip(
                                    label = "Merge",
                                    icon = AppIcons.MergeType,
                                    onClick = {
                                        val (next, newSel) = LyricsEditorOps.mergeSelectedLines(lines, multiSelectedIndices)
                                        mutateLines(next, nextSelectedFocus = newSel.firstOrNull() ?: 0, nextMultiSelection = newSel)
                                    }
                                )
                            }
                            EditorCompactActionChip(
                                label = "Clear Time",
                                onClick = {
                                    mutateLines(LyricsEditorOps.clearSelectedTimestamps(lines, multiSelectedIndices))
                                }
                            )
                            EditorCompactActionChip(
                                label = "Delete",
                                icon = Icons.Default.Delete,
                                onClick = {
                                    val (next, focus) = LyricsEditorOps.deleteSelectedLines(lines, multiSelectedIndices)
                                    mutateLines(next, nextSelectedFocus = focus, nextMultiSelection = emptySet())
                                }
                            )
                            EditorCompactActionChip(
                                label = "Clear",
                                icon = Icons.Default.Close,
                                onClick = { multiSelectedIndices = emptySet() }
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = CadenceSpacing.md, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EditorCompactActionChip(
                            label = "Select All",
                            icon = AppIcons.SelectAll,
                            enabled = lines.isNotEmpty(),
                            onClick = {
                                multiSelectedIndices = lines.indices.toSet()
                            }
                        )
                        EditorCompactActionChip(
                            label = "Dup Line",
                            icon = AppIcons.ContentCopy,
                            enabled = lines.isNotEmpty(),
                            onClick = {
                                val idx = selectedLineIdx.coerceIn(0, lines.lastIndex)
                                val (next, newSel) = LyricsEditorOps.duplicateSelectedLines(lines, setOf(idx), clearTimestamps = true)
                                mutateLines(next, nextSelectedFocus = newSel.firstOrNull() ?: idx)
                            },
                            modifier = Modifier.testTag("sync_quick_dup_line_btn")
                        )
                        EditorCompactActionChip(
                            label = "Dup Verse",
                            icon = AppIcons.Lyrics,
                            enabled = lines.isNotEmpty(),
                            onClick = {
                                val idx = selectedLineIdx.coerceIn(0, lines.lastIndex)
                                val verse = LyricsEditorOps.findVerseRange(lines, idx)
                                val (next, newSel) = LyricsEditorOps.duplicateSelectedLines(lines, verse, clearTimestamps = true)
                                mutateLines(next, nextSelectedFocus = newSel.minOrNull() ?: idx)
                                onShowMessage("Duplicated ${verse.size}-line verse below (ready to stamp).")
                            },
                            modifier = Modifier.testTag("sync_quick_dup_verse_btn")
                        )
                        EditorCompactActionChip(
                            label = "+ Section Break",
                            icon = AppIcons.DragHandle,
                            onClick = {
                                val (next, insertedIdx) = LyricsEditorOps.insertLineRelative(
                                    lines = lines,
                                    anchorIndex = selectedLineIdx,
                                    after = true,
                                    text = ""
                                )
                                mutateLines(next, nextSelectedFocus = insertedIdx)
                            }
                        )
                        EditorCompactActionChip(
                            label = "+ ♪ Break",
                            icon = AppIcons.MusicNote,
                            onClick = {
                                val (next, insertedIdx) = LyricsEditorOps.insertLineRelative(
                                    lines = lines,
                                    anchorIndex = selectedLineIdx,
                                    after = true,
                                    text = "♪"
                                )
                                mutateLines(next, nextSelectedFocus = insertedIdx)
                            }
                        )
                        EditorCompactActionChip(
                            label = "All -0.1s",
                            enabled = syncedCount > 0,
                            onClick = {
                                history.push(lines)
                                onShiftAll(-100L)
                            }
                        )
                        EditorCompactActionChip(
                            label = "All +0.1s",
                            enabled = syncedCount > 0,
                            onClick = {
                                history.push(lines)
                                onShiftAll(100L)
                            }
                        )
                        EditorCompactActionChip(
                            label = "Sort Time",
                            icon = AppIcons.Sort,
                            enabled = lines.size > 1 && syncedCount > 0,
                            onClick = {
                                mutateLines(LyricsEditorOps.sortLinesByTimestamp(lines), nextSelectedFocus = 0)
                                onShowMessage("Sorted timeline by timestamp.")
                            }
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (lines.isEmpty()) {
                EmptyStateView(
                    title = "Timeline Is Empty",
                    subtitle = "Add lines manually or switch to Plain Text to paste lyrics, then tap STAMP while the song plays.",
                    actionLabel = "Add First Line",
                    onAction = {
                        val (next, idx) = LyricsEditorOps.insertLineRelative(lines, 0, after = true, text = "")
                        mutateLines(next, nextSelectedFocus = idx, requestTextFocus = true)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LazyColumn(
                    state = syncListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = if (multiSelectMode) 136.dp else CadenceSpacing.xxl)
                ) {
                    itemsIndexed(lines, key = { _, l -> l.id }, contentType = { _, _ -> "lyric_sync_row" }) { idx, line ->
                        val isFocused = idx == selectedLineIdx
                        val isMultiPicked = multiSelectMode && idx in multiSelectedIndices
                        val isLive = idx == activeLineIdx
                        val isBlank = line.text.isBlank()
                        val stanzaInfo = stanzaIndices[idx]
                        val lineFocusRequester = remember(line.id) {
                            focusRequesters.getOrPut(line.id) { FocusRequester() }
                        }
                        var rowMenuOpen by remember { mutableStateOf(false) }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .dragReorderItem(reorderState, line.id)
                                .testTag("sync_line_row_$idx")
                        ) {
                            // Section / Verse Header matching Verses aesthetic
                            if (stanzaInfo != null) {
                                val (secNum, secCount) = stanzaInfo
                                val verseRange = remember(lines, idx) {
                                    LyricsEditorOps.findVerseRange(lines, idx)
                                }
                                val allVerseSelected = verseRange.isNotEmpty() && verseRange.all { it in multiSelectedIndices }
                                Surface(
                                    color = ext.tonalSurface.copy(alpha = 0.72f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = CadenceSpacing.md, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Section $secNum • $secCount ${if (secCount == 1) "line" else "lines"}",
                                            style = MaterialTheme.typography.overline.tabular(),
                                            color = ext.subtleText,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = {
                                                multiSelectedIndices = if (allVerseSelected) {
                                                    multiSelectedIndices - verseRange
                                                } else {
                                                    multiSelectedIndices + verseRange
                                                }
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            SingleLineButtonLabel(
                                                text = if (allVerseSelected) "Unselect" else "Select Verse",
                                                style = MaterialTheme.typography.caption,
                                                color = MaterialTheme.colors.primary
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                val (dupLines, newSel) = LyricsEditorOps.duplicateSelectedLines(
                                                    lines = lines,
                                                    selectedIndices = verseRange,
                                                    clearTimestamps = true
                                                )
                                                mutateLines(
                                                    dupLines,
                                                    nextSelectedFocus = newSel.minOrNull() ?: idx,
                                                    nextMultiSelection = newSel
                                                )
                                                onShowMessage("Duplicated Section $secNum below (ready to stamp).")
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            SingleLineButtonLabel(
                                                text = "Dup Verse",
                                                style = MaterialTheme.typography.caption,
                                                color = MaterialTheme.colors.primary
                                            )
                                        }
                                    }
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            }

                            if (isBlank && !isFocused) {
                                // Unfocused blank row renders as clean Section Break divider
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isMultiPicked) ext.primaryContainer.copy(alpha = 0.42f) else Color.Transparent)
                                        .combinedClickable(
                                            onClick = {
                                                if (multiSelectMode) {
                                                    toggleMultiSelection(idx)
                                                } else {
                                                    focusLine(idx, requestInputFocus = true)
                                                }
                                            },
                                            onLongClick = {
                                                if (gesturePrefs.hapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                toggleMultiSelection(idx)
                                            }
                                        )
                                        .padding(horizontal = CadenceSpacing.md, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (multiSelectMode) {
                                        Checkbox(
                                            checked = isMultiPicked,
                                            onCheckedChange = { toggleMultiSelection(idx) },
                                            modifier = Modifier
                                                .padding(end = CadenceSpacing.xs)
                                                .testTag("sync_line_checkbox_$idx")
                                        )
                                    }
                                    Divider(modifier = Modifier.weight(1f), color = ext.dividerColor)
                                    Text(
                                        text = if (line.timeMs != null) {
                                            "  Section Break • ${LrcParser.formatTimestamp(line.timeMs)}  "
                                        } else {
                                            "  Section Break  "
                                        },
                                        style = MaterialTheme.typography.overline.tabular(),
                                        color = ext.subtleText,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    Divider(modifier = Modifier.weight(1f), color = ext.dividerColor)
                                    if (!multiSelectMode) {
                                        DragReorderHandle(
                                            reorderState = reorderState,
                                            itemKey = line.id,
                                            contentDescription = "Drag to reorder section break ${idx + 1}",
                                            modifier = Modifier.testTag("sync_line_drag_handle_$idx")
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val (next, focus) = LyricsEditorOps.deleteSelectedLines(lines, setOf(idx))
                                            mutateLines(next, nextSelectedFocus = focus)
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove break", tint = ext.subtleText, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            } else {
                                // Clean Verses-style row with inline BasicTextField, Timestamp pill below, Checkbox in selection, and Drag Handle
                                val rowBg = when {
                                    isMultiPicked -> ext.primaryContainer.copy(alpha = 0.56f)
                                    isFocused -> ext.primaryContainer.copy(alpha = 0.28f)
                                    isLive -> ext.secondaryContainer.copy(alpha = 0.26f)
                                    else -> Color.Transparent
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rowBg)
                                        .combinedClickable(
                                            onClick = {
                                                if (multiSelectMode) {
                                                    toggleMultiSelection(idx)
                                                } else {
                                                    focusLine(idx, requestInputFocus = true)
                                                }
                                            },
                                            onLongClick = {
                                                if (gesturePrefs.hapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                toggleMultiSelection(idx)
                                            }
                                        )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                start = CadenceSpacing.md,
                                                end = CadenceSpacing.xs,
                                                top = if (isFocused) 10.dp else 8.dp,
                                                bottom = if (isFocused) 6.dp else 8.dp
                                            )
                                    ) {
                                        if (multiSelectMode) {
                                            Checkbox(
                                                checked = isMultiPicked,
                                                onCheckedChange = { toggleMultiSelection(idx) },
                                                modifier = Modifier
                                                    .padding(end = CadenceSpacing.xs)
                                                    .testTag("sync_line_checkbox_$idx")
                                            )
                                        } else {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.overline.tabular(),
                                                fontWeight = if (isLive || isFocused) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isLive -> MaterialTheme.colors.primary
                                                    isFocused -> MaterialTheme.colors.onSurface
                                                    else -> ext.subtleText
                                                },
                                                modifier = Modifier.width(26.dp)
                                            )
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp)
                                            ) {
                                                if (line.text.isEmpty()) {
                                                    Text(
                                                        text = if (isBlank) "Section break (type lyric or tap ♪ below)" else "Lyric line or ♪",
                                                        style = MaterialTheme.typography.body2,
                                                        color = ext.subtleText.copy(alpha = 0.65f)
                                                    )
                                                }
                                                BasicTextField(
                                                    value = line.text,
                                                    onValueChange = { updatedText ->
                                                        if (lastTextEditLineId != line.id) {
                                                            history.push(lines)
                                                            lastTextEditLineId = line.id
                                                        }
                                                        val m = lines.toMutableList()
                                                        m[idx] = line.copy(text = updatedText, words = emptyList())
                                                        onUpdateLines(m)
                                                    },
                                                    textStyle = MaterialTheme.typography.body1.copy(
                                                        color = MaterialTheme.colors.onSurface,
                                                        fontWeight = if (isFocused || isLive) FontWeight.Medium else FontWeight.Normal
                                                    ),
                                                    cursorBrush = SolidColor(MaterialTheme.colors.primary),
                                                    maxLines = 3,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(lineFocusRequester)
                                                        .onFocusChanged { focusState ->
                                                            if (focusState.isFocused && selectedLineIdx != idx && !multiSelectMode) {
                                                                onSelectedLineIdxChange(idx)
                                                            }
                                                        }
                                                        .testTag("sync_line_input_$idx")
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            // Timestamp pill + quick live indicator below input
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (line.timeMs != null) ext.primaryContainer else ext.tonalSurface,
                                                    border = if (line.timeMs == null) BorderStroke(0.8.dp, ext.dividerColor) else null,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable {
                                                            if (multiSelectMode) {
                                                                toggleMultiSelection(idx)
                                                            } else {
                                                                onSelectedLineIdxChange(idx)
                                                                if (line.timeMs != null) {
                                                                    onSeekToLine(line)
                                                                } else {
                                                                    history.push(lines)
                                                                    val m = lines.toMutableList()
                                                                    m[idx] = line.copy(timeMs = progressFlow.value.positionMs.coerceAtLeast(0L))
                                                                    mutateLines(m, nextSelectedFocus = idx, recordUndo = false)
                                                                }
                                                            }
                                                        }
                                                        .testTag("sync_line_timestamp_$idx")
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    ) {
                                                        if (line.timeMs != null) {
                                                            Icon(
                                                                Icons.Default.PlayArrow,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colors.primary,
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = line.timeMs?.let { LrcParser.formatTimestamp(it) } ?: "[--:--.--]",
                                                            fontFamily = JetBrainsMonoFamily,
                                                            style = MaterialTheme.typography.caption.tabular(),
                                                            color = if (line.timeMs != null) MaterialTheme.colors.primary else ext.subtleText
                                                        )
                                                    }
                                                }
                                                if (isLive) {
                                                    Text(
                                                        text = "PLAYING",
                                                        style = MaterialTheme.typography.overline,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colors.primary
                                                    )
                                                }
                                            }
                                        }

                                        if (!multiSelectMode) {
                                            if (!isFocused) {
                                                IconButton(
                                                    onClick = {
                                                        history.push(lines)
                                                        lastTextEditLineId = null
                                                        val m = lines.toMutableList()
                                                        m[idx] = line.copy(timeMs = progressFlow.value.positionMs.coerceAtLeast(0L))
                                                        onUpdateLines(m)
                                                        onSelectedLineIdxChange(idx)
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        AppIcons.Timer,
                                                        contentDescription = "Stamp this line",
                                                        tint = ext.subtleText,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            DragReorderHandle(
                                                reorderState = reorderState,
                                                itemKey = line.id,
                                                contentDescription = "Drag to reorder line ${idx + 1}",
                                                modifier = Modifier.testTag("sync_line_drag_handle_$idx")
                                            )
                                        }
                                    }

                                    // Contextual tools strip shown directly underneath the focused line
                                    if (isFocused && !multiSelectMode) {
                                        Surface(
                                            color = ext.elevatedSurface.copy(alpha = 0.88f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("sync_focused_tools_$idx")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState())
                                                    .padding(horizontal = CadenceSpacing.md, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.xs)
                                            ) {
                                                EditorCompactActionChip(
                                                    label = "Stamp",
                                                    icon = AppIcons.Timer,
                                                    highlighted = true,
                                                    onClick = {
                                                        history.push(lines)
                                                        lastTextEditLineId = null
                                                        val m = lines.toMutableList()
                                                        m[idx] = line.copy(timeMs = progressFlow.value.positionMs.coerceAtLeast(0L))
                                                        onUpdateLines(m)
                                                        onSelectedLineIdxChange(idx)
                                                    },
                                                    modifier = Modifier.testTag("sync_focus_stamp_btn")
                                                )
                                                if (line.timeMs != null) {
                                                    EditorCompactActionChip(
                                                        label = "Seek",
                                                        icon = Icons.Default.PlayArrow,
                                                        onClick = { onSeekToLine(line) },
                                                        modifier = Modifier.testTag("sync_focus_seek_btn")
                                                    )
                                                }
                                                EditorCompactActionChip(
                                                    label = "-0.5s",
                                                    onClick = {
                                                        history.push(lines)
                                                        val m = lines.toMutableList()
                                                        m[idx] = line.copy(timeMs = ((line.timeMs ?: progressFlow.value.positionMs) - 500L).coerceAtLeast(0L))
                                                        onUpdateLines(m)
                                                    }
                                                )
                                                EditorCompactActionChip(
                                                    label = "-0.1s",
                                                    onClick = {
                                                        history.push(lines)
                                                        val m = lines.toMutableList()
                                                        m[idx] = line.copy(timeMs = ((line.timeMs ?: progressFlow.value.positionMs) - 100L).coerceAtLeast(0L))
                                                        onUpdateLines(m)
                                                    }
                                                )
                                                EditorCompactActionChip(
                                                    label = "+0.1s",
                                                    onClick = {
                                                        history.push(lines)
                                                        val m = lines.toMutableList()
                                                        m[idx] = line.copy(timeMs = (line.timeMs ?: progressFlow.value.positionMs) + 100L)
                                                        onUpdateLines(m)
                                                    }
                                                )
                                                EditorCompactActionChip(
                                                    label = "+0.5s",
                                                    onClick = {
                                                        history.push(lines)
                                                        val m = lines.toMutableList()
                                                        m[idx] = line.copy(timeMs = (line.timeMs ?: progressFlow.value.positionMs) + 500L)
                                                        onUpdateLines(m)
                                                    }
                                                )
                                                if (isBlank) {
                                                    EditorCompactActionChip(
                                                        label = "Make ♪",
                                                        icon = AppIcons.MusicNote,
                                                        onClick = {
                                                            history.push(lines)
                                                            val m = lines.toMutableList()
                                                            m[idx] = line.copy(text = "♪")
                                                            onUpdateLines(m)
                                                        }
                                                    )
                                                } else {
                                                    EditorCompactActionChip(
                                                        label = "Duplicate",
                                                        icon = AppIcons.ContentCopy,
                                                        onClick = {
                                                            val (next, newSel) = LyricsEditorOps.duplicateSelectedLines(lines, setOf(idx), clearTimestamps = true)
                                                            mutateLines(next, nextSelectedFocus = newSel.firstOrNull() ?: idx)
                                                        }
                                                    )
                                                }
                                                EditorCompactActionChip(
                                                    label = "+ Line",
                                                    icon = Icons.Default.Add,
                                                    onClick = {
                                                        val (next, insIdx) = LyricsEditorOps.insertLineRelative(lines, idx, after = true)
                                                        mutateLines(next, nextSelectedFocus = insIdx, requestTextFocus = true)
                                                    }
                                                )
                                                if (line.text.trim().length >= 2) {
                                                    EditorCompactActionChip(
                                                        label = "Split",
                                                        onClick = {
                                                            val (next, focus) = LyricsEditorOps.splitLine(lines, idx)
                                                            mutateLines(next, nextSelectedFocus = focus)
                                                        }
                                                    )
                                                }
                                                if (idx < lines.lastIndex) {
                                                    EditorCompactActionChip(
                                                        label = "Merge ↓",
                                                        icon = AppIcons.MergeType,
                                                        onClick = {
                                                            val (next, focus) = LyricsEditorOps.mergeLineWithNext(lines, idx)
                                                            mutateLines(next, nextSelectedFocus = focus)
                                                        }
                                                    )
                                                }
                                                if (line.timeMs != null) {
                                                    EditorCompactActionChip(
                                                        label = "Clear Time",
                                                        onClick = {
                                                            mutateLines(LyricsEditorOps.clearSelectedTimestamps(lines, setOf(idx)), nextSelectedFocus = idx)
                                                        }
                                                    )
                                                }
                                                EditorCompactActionChip(
                                                    label = "Delete",
                                                    icon = Icons.Default.Delete,
                                                    onClick = {
                                                        focusManager.clearFocus()
                                                        val (next, focus) = LyricsEditorOps.deleteSelectedLines(lines, setOf(idx))
                                                        mutateLines(next, nextSelectedFocus = focus)
                                                    }
                                                )
                                                Box {
                                                    IconButton(
                                                        onClick = { rowMenuOpen = true },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(Icons.Default.MoreVert, contentDescription = "More line tools", modifier = Modifier.size(16.dp))
                                                    }
                                                    SyncLineOverflowMenu(
                                                        expanded = rowMenuOpen,
                                                        onDismiss = { rowMenuOpen = false },
                                                        idx = idx,
                                                        lineCount = lines.size,
                                                        hasTimestamp = line.timeMs != null,
                                                        canSplit = line.text.trim().length >= 2,
                                                        onSelectVerse = { selectVerseAt(idx) },
                                                        onDuplicate = {
                                                            val (next, newSel) = LyricsEditorOps.duplicateSelectedLines(lines, setOf(idx), clearTimestamps = true)
                                                            mutateLines(next, nextSelectedFocus = newSel.firstOrNull() ?: idx)
                                                        },
                                                        onInsertAbove = {
                                                            val (next, insIdx) = LyricsEditorOps.insertLineRelative(lines, idx, after = false)
                                                            mutateLines(next, nextSelectedFocus = insIdx, requestTextFocus = true)
                                                        },
                                                        onInsertBelow = {
                                                            val (next, insIdx) = LyricsEditorOps.insertLineRelative(lines, idx, after = true)
                                                            mutateLines(next, nextSelectedFocus = insIdx, requestTextFocus = true)
                                                        },
                                                        onInsertBreakBelow = {
                                                            val (next, insIdx) = LyricsEditorOps.insertLineRelative(lines, idx, after = true, text = "♪")
                                                            mutateLines(next, nextSelectedFocus = insIdx)
                                                        },
                                                        onSplit = {
                                                            val (next, focus) = LyricsEditorOps.splitLine(lines, idx)
                                                            mutateLines(next, nextSelectedFocus = focus)
                                                        },
                                                        onMergeNext = {
                                                            val (next, focus) = LyricsEditorOps.mergeLineWithNext(lines, idx)
                                                            mutateLines(next, nextSelectedFocus = focus)
                                                        },
                                                        onClearTime = {
                                                            mutateLines(LyricsEditorOps.clearSelectedTimestamps(lines, setOf(idx)), nextSelectedFocus = idx)
                                                        },
                                                        onDelete = {
                                                            val (next, focus) = LyricsEditorOps.deleteSelectedLines(lines, setOf(idx))
                                                            mutateLines(next, nextSelectedFocus = focus)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                                }
                            }
                        }
                    }
                }
            }

            if (multiSelectMode) {
                val allSelected = lines.isNotEmpty() && multiSelectedIndices.size == lines.size
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                ) {
                    SelectAllMiniFab(
                        allSelected = allSelected,
                        onToggleSelectAll = {
                            multiSelectedIndices = if (allSelected) emptySet() else lines.indices.toSet()
                        },
                        contentDescription = if (allSelected) "Select None" else "Select All",
                        testTag = "sync_select_all_fab"
                    )
                    ExtendedFloatingActionButton(
                        onClick = { multiSelectedIndices = emptySet() },
                        backgroundColor = MaterialTheme.colors.primary,
                        contentColor = MaterialTheme.colors.onPrimary,
                        elevation = cadenceFabElevation(4.dp, 6.dp),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Done selecting"
                            )
                        },
                        text = {
                            SingleLineButtonLabel("${multiSelectedIndices.size} selected • Done")
                        },
                        modifier = Modifier.testTag("sync_selection_done_fab")
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncLineOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    idx: Int,
    lineCount: Int,
    hasTimestamp: Boolean,
    canSplit: Boolean,
    onSelectVerse: () -> Unit,
    onDuplicate: () -> Unit,
    onInsertAbove: () -> Unit,
    onInsertBelow: () -> Unit,
    onInsertBreakBelow: () -> Unit,
    onSplit: () -> Unit,
    onMergeNext: () -> Unit,
    onClearTime: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(onClick = { onDismiss(); onDuplicate() }) { Text("Duplicate Line Below") }
        DropdownMenuItem(onClick = { onDismiss(); onSelectVerse() }) { Text("Select Whole Verse") }
        Divider()
        DropdownMenuItem(onClick = { onDismiss(); onInsertAbove() }) { Text("Insert Line Above") }
        DropdownMenuItem(onClick = { onDismiss(); onInsertBelow() }) { Text("Insert Line Below") }
        DropdownMenuItem(onClick = { onDismiss(); onInsertBreakBelow() }) { Text("Insert ♪ Break Below") }
        Divider()
        DropdownMenuItem(enabled = canSplit, onClick = { onDismiss(); onSplit() }) { Text("Split Line in Two") }
        DropdownMenuItem(enabled = idx < lineCount - 1, onClick = { onDismiss(); onMergeNext() }) { Text("Merge with Next Line") }
        Divider()
        DropdownMenuItem(enabled = hasTimestamp, onClick = { onDismiss(); onClearTime() }) { Text("Clear Timestamp") }
        DropdownMenuItem(onClick = { onDismiss(); onDelete() }) { Text("Delete Line") }
    }
}

@Composable
private fun EditorCompactActionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    highlighted: Boolean = false,
    enabled: Boolean = true
) {
    val ext = LocalCadenceTheme.current
    val bg = when {
        !enabled -> ext.tonalSurface.copy(alpha = 0.5f)
        highlighted -> ext.primaryContainer
        else -> ext.tonalSurface
    }
    val fg = when {
        !enabled -> ext.subtleText.copy(alpha = 0.45f)
        highlighted -> MaterialTheme.colors.primary
        else -> MaterialTheme.colors.onSurface
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.caption.copy(
                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = fg,
                maxLines = 1
            )
        }
    }
}
