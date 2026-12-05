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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalGesturePrefs
import com.example.ui.components.SelectAllMiniFab
import com.example.ui.components.SingleLineButtonLabel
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

private data class PlainLineEntry(
    val uid: Long,
    val text: String
)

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

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PlainLyricsEditorContent(
    trackId: Long,
    plainDraft: String,
    onPlainDraftChange: (String) -> Unit,
    onSyncToTimeline: (String) -> Unit,
    onSaveLyrics: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    val gesturePrefs = LocalGesturePrefs.current
    val isCompact = LocalIsCompactWidth.current

    var subMode by remember(trackId) { mutableIntStateOf(0) } // 0 = Raw Text, 1 = Verses & Lines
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

    // Stable entry IDs for Verses & Lines organizer mode
    var nextEntryUid by remember(trackId) { mutableIntStateOf(1) }
    var lineEntries by remember(trackId) {
        mutableStateOf(
            plainDraft.split('\n').map { PlainLineEntry(uid = (nextEntryUid++).toLong(), text = it) }
        )
    }
    var selectedLineIndices by remember(trackId) { mutableStateOf<Set<Int>>(emptySet()) }
    var lastSyncedTextFromEntries by remember(trackId) { mutableStateOf(plainDraft) }

    LaunchedEffect(plainDraft, subMode) {
        if (plainDraft != lastSyncedTextFromEntries) {
            val newLines = plainDraft.split('\n')
            val old = lineEntries
            lineEntries = newLines.mapIndexed { i, text ->
                val reusedId = old.getOrNull(i)?.uid ?: (nextEntryUid++).toLong()
                PlainLineEntry(uid = reusedId, text = text)
            }
            lastSyncedTextFromEntries = plainDraft
            selectedLineIndices = selectedLineIndices.filter { it in newLines.indices }.toSet()
        }
    }

    fun commitEntries(updated: List<PlainLineEntry>, newSelection: Set<Int> = selectedLineIndices, recordUndo: Boolean = true) {
        if (recordUndo) {
            history.push(plainDraft)
        }
        lineEntries = updated
        selectedLineIndices = newSelection.filter { it in updated.indices }.toSet()
        val joined = updated.joinToString("\n") { it.text }
        lastSyncedTextFromEntries = joined
        if (recordUndo) {
            lastCommittedSnapshot = joined
        }
        onPlainDraftChange(joined)
    }

    var focusedEntryUid by remember(trackId) { mutableStateOf<Long?>(null) }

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
                    Text(
                        text = "$nonEmptyCount lines • $sectionCount sections",
                        style = MaterialTheme.typography.caption.tabular(),
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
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
                    Spacer(Modifier.width(4.dp))
                    // Sub-mode pill switcher: Text vs Verses
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ext.tonalSurface
                    ) {
                        Row(modifier = Modifier.padding(2.dp)) {
                            EditorSegmentPill(
                                label = "Text",
                                selected = subMode == 0,
                                onClick = {
                                    subMode = 0
                                    selectedLineIndices = emptySet()
                                },
                                modifier = Modifier.testTag("plain_mode_text_btn")
                            )
                            EditorSegmentPill(
                                label = "Verses",
                                selected = subMode == 1,
                                onClick = { subMode = 1 },
                                modifier = Modifier.testTag("plain_mode_verses_btn")
                            )
                        }
                    }
                }

                Divider(color = ext.dividerColor, thickness = 0.6.dp)

                if (subMode == 0) {
                    // Text mode pro tools strip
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
                } else {
                    // Verses & Lines organizer contextual bar
                    if (selectedLineIndices.isNotEmpty()) {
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
                                    text = "${selectedLineIndices.size} sel",
                                    style = MaterialTheme.typography.caption.tabular().copy(fontWeight = FontWeight.Bold),
                                    color = ext.onPrimaryContainer,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                                EditorCompactActionChip(
                                    label = "Duplicate",
                                    icon = AppIcons.ContentCopy,
                                    highlighted = true,
                                    onClick = {
                                        val raw = lineEntries.map { it.text }
                                        val (dupTexts, newSel) = LyricsEditorOps.duplicateSelectedStrings(raw, selectedLineIndices)
                                        val rebuilt = dupTexts.map { PlainLineEntry((nextEntryUid++).toLong(), it) }
                                        commitEntries(rebuilt, newSel)
                                        onShowMessage("Duplicated ${selectedLineIndices.size} line(s).")
                                    },
                                    modifier = Modifier.testTag("plain_batch_dup_btn")
                                )
                                EditorCompactActionChip(
                                    label = "Up",
                                    icon = AppIcons.ArrowUpward,
                                    onClick = {
                                        val indices = selectedLineIndices.filter { it in lineEntries.indices }.toSet()
                                        val out = lineEntries.toMutableList()
                                        val sel = indices.toMutableSet()
                                        for (i in 1 until out.size) {
                                            if (i in sel && (i - 1) !in sel) {
                                                val tmp = out[i - 1]; out[i - 1] = out[i]; out[i] = tmp
                                                sel.remove(i); sel.add(i - 1)
                                            }
                                        }
                                        commitEntries(out, sel)
                                    }
                                )
                                EditorCompactActionChip(
                                    label = "Down",
                                    icon = AppIcons.ArrowDownward,
                                    onClick = {
                                        val indices = selectedLineIndices.filter { it in lineEntries.indices }.toSet()
                                        val out = lineEntries.toMutableList()
                                        val sel = indices.toMutableSet()
                                        for (i in (out.size - 2) downTo 0) {
                                            if (i in sel && (i + 1) !in sel) {
                                                val tmp = out[i + 1]; out[i + 1] = out[i]; out[i] = tmp
                                                sel.remove(i); sel.add(i + 1)
                                            }
                                        }
                                        commitEntries(out, sel)
                                    }
                                )
                                if (selectedLineIndices.size >= 2) {
                                    EditorCompactActionChip(
                                        label = "Merge",
                                        icon = AppIcons.MergeType,
                                        onClick = {
                                            val (mergedTexts, newSel) = LyricsEditorOps.mergeSelectedStrings(
                                                lineEntries.map { it.text },
                                                selectedLineIndices
                                            )
                                            commitEntries(
                                                mergedTexts.map { PlainLineEntry((nextEntryUid++).toLong(), it) },
                                                newSel
                                            )
                                        }
                                    )
                                }
                                EditorCompactActionChip(
                                    label = "Delete",
                                    icon = Icons.Default.Delete,
                                    onClick = {
                                        val remaining = lineEntries.filterIndexed { idx, _ -> idx !in selectedLineIndices }
                                        commitEntries(remaining, emptySet())
                                    }
                                )
                                EditorCompactActionChip(
                                    label = "Clear",
                                    icon = Icons.Default.Close,
                                    onClick = { selectedLineIndices = emptySet() }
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
                                onClick = {
                                    selectedLineIndices = lineEntries.indices.filter { lineEntries[it].text.isNotBlank() }.toSet()
                                }
                            )
                            EditorCompactActionChip(
                                label = "+ Line",
                                icon = Icons.Default.Add,
                                onClick = {
                                    commitEntries(lineEntries + PlainLineEntry((nextEntryUid++).toLong(), ""))
                                }
                            )
                            EditorCompactActionChip(
                                label = "+ Section Break",
                                icon = AppIcons.DragHandle,
                                onClick = {
                                    commitEntries(lineEntries + PlainLineEntry((nextEntryUid++).toLong(), ""))
                                }
                            )
                            EditorCompactActionChip(
                                label = "+ ♪ Break",
                                icon = AppIcons.MusicNote,
                                onClick = {
                                    commitEntries(lineEntries + PlainLineEntry((nextEntryUid++).toLong(), "♪"))
                                }
                            )
                        }
                    }
                }
            }
        }

        // Main Content Area
        if (subMode == 0) {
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
        } else {
            val textsSnapshot = remember(lineEntries) { lineEntries.map { it.text } }
            // Precompute stanza labels cleanly
            val stanzaIndices = remember(textsSnapshot) {
                val map = HashMap<Int, Pair<Int, Int>>() // startLineIdx -> (sectionNum, lineCount)
                var sec = 0
                var i = 0
                while (i < textsSnapshot.size) {
                    if (textsSnapshot[i].isNotBlank()) {
                        sec++
                        val start = i
                        var count = 0
                        while (i < textsSnapshot.size && textsSnapshot[i].isNotBlank()) {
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

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = CadenceSpacing.xl)
            ) {
                itemsIndexed(
                    items = lineEntries,
                    key = { _, item -> item.uid }
                ) { idx, entry ->
                    val stanzaInfo = stanzaIndices[idx]
                    val isSelected = idx in selectedLineIndices
                    val isBlank = entry.text.isBlank()

                    if (stanzaInfo != null) {
                        val (secNum, secCount) = stanzaInfo
                        val verseRange = remember(textsSnapshot, idx) {
                            LyricsEditorOps.findVerseRangeStrings(textsSnapshot, idx)
                        }
                        val allVerseSelected = verseRange.isNotEmpty() && verseRange.all { it in selectedLineIndices }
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
                                        selectedLineIndices = if (allVerseSelected) {
                                            selectedLineIndices - verseRange
                                        } else {
                                            selectedLineIndices + verseRange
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
                                        val (dupTexts, newSel) = LyricsEditorOps.duplicateSelectedStrings(
                                            textsSnapshot,
                                            verseRange
                                        )
                                        commitEntries(
                                            dupTexts.map { PlainLineEntry((nextEntryUid++).toLong(), it) },
                                            newSel
                                        )
                                        onShowMessage("Duplicated Section $secNum below.")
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
                    }

                    if (isBlank && focusedEntryUid != entry.uid) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSelected) ext.primaryContainer.copy(alpha = 0.35f) else Color.Transparent)
                                .combinedClickable(
                                    onClick = {
                                        selectedLineIndices = if (isSelected) selectedLineIndices - idx else selectedLineIndices + idx
                                    },
                                    onLongClick = {
                                        if (gesturePrefs.hapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        selectedLineIndices = if (isSelected) selectedLineIndices - idx else selectedLineIndices + idx
                                    }
                                )
                                .padding(horizontal = CadenceSpacing.md, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Divider(modifier = Modifier.weight(1f), color = ext.dividerColor)
                            Text(
                                text = "  Section Break  ",
                                style = MaterialTheme.typography.overline,
                                color = ext.subtleText,
                                modifier = Modifier.clickable { focusedEntryUid = entry.uid }
                            )
                            Divider(modifier = Modifier.weight(1f), color = ext.dividerColor)
                            IconButton(
                                onClick = {
                                    val m = lineEntries.toMutableList()
                                    m.removeAt(idx)
                                    commitEntries(m)
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove break", tint = ext.subtleText, modifier = Modifier.size(14.dp))
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSelected) ext.primaryContainer.copy(alpha = 0.42f) else Color.Transparent)
                                .combinedClickable(
                                    onClick = {
                                        selectedLineIndices = if (isSelected) selectedLineIndices - idx else selectedLineIndices + idx
                                    },
                                    onLongClick = {
                                        if (gesturePrefs.hapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        selectedLineIndices = if (isSelected) selectedLineIndices - idx else selectedLineIndices + idx
                                    }
                                )
                                .padding(horizontal = CadenceSpacing.md, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EditorSelectionCheck(
                                checked = isSelected,
                                onToggle = {
                                    selectedLineIndices = if (isSelected) selectedLineIndices - idx else selectedLineIndices + idx
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.overline.tabular(),
                                color = ext.subtleText,
                                modifier = Modifier.width(24.dp)
                            )
                            BasicTextField(
                                value = entry.text,
                                onValueChange = { updated ->
                                    val m = lineEntries.toMutableList()
                                    m[idx] = entry.copy(text = updated)
                                    commitEntries(m, recordUndo = false)
                                },
                                textStyle = MaterialTheme.typography.body2.copy(color = MaterialTheme.colors.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colors.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { focusState ->
                                        if (focusState.isFocused) {
                                            focusedEntryUid = entry.uid
                                        } else if (focusedEntryUid == entry.uid) {
                                            focusedEntryUid = null
                                        }
                                    }
                                    .padding(vertical = 4.dp)
                            )
                            IconButton(
                                onClick = {
                                    val (dupTexts, newSel) = LyricsEditorOps.duplicateSelectedStrings(textsSnapshot, setOf(idx))
                                    commitEntries(dupTexts.map { PlainLineEntry((nextEntryUid++).toLong(), it) }, newSel)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(AppIcons.ContentCopy, contentDescription = "Duplicate line", tint = ext.subtleText, modifier = Modifier.size(16.dp))
                            }
                        }
                        Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    }
                }
            }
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

    val history = remember(trackId) { UndoRedoHistory<List<LrcLine>>() }
    var lastTextEditLineId by remember(trackId) { mutableStateOf<String?>(null) }
    var multiSelectedIndices by remember(trackId) { mutableStateOf<Set<Int>>(emptySet()) }
    val multiSelectMode = multiSelectedIndices.isNotEmpty()
    var headerMenuOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = multiSelectMode) {
        multiSelectedIndices = emptySet()
    }

    LaunchedEffect(lines.size) {
        if (multiSelectedIndices.any { it !in lines.indices }) {
            multiSelectedIndices = multiSelectedIndices.filter { it in lines.indices }.toSet()
        }
    }

    fun mutateLines(
        nextLines: List<LrcLine>,
        nextSelectedFocus: Int = selectedLineIdx,
        nextMultiSelection: Set<Int> = multiSelectedIndices,
        recordUndo: Boolean = true
    ) {
        if (recordUndo && nextLines != lines) {
            history.push(lines)
            lastTextEditLineId = null
        }
        onUpdateLines(nextLines)
        if (nextLines.isNotEmpty()) {
            onSelectedLineIdxChange(nextSelectedFocus.coerceIn(0, nextLines.lastIndex))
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

    val syncedCount = remember(lines) { lines.count { it.timeMs != null } }

    Column(modifier = Modifier.fillMaxSize()) {
        // Studio Transport & Sync Header
        Surface(color = ext.elevatedSurface, elevation = cadenceSurfaceElevation(2.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Row 1: Clock + Transport + Undo/Redo + Tools Menu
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
                            text = "$syncedCount/${lines.size} synced",
                            style = MaterialTheme.typography.overline.tabular(),
                            color = ext.subtleText,
                            maxLines = 1
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onSeekBy(-5000L) }) {
                            Icon(AppIcons.Replay5, contentDescription = "Back 5s")
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colors.primary,
                            elevation = cadenceSurfaceElevation(2.dp),
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(48.dp)
                        ) {
                            IconButton(
                                onClick = onTogglePlayPause,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (isBufferingForActiveTrack && isCurrentPlayingTrack) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colors.onPrimary,
                                        strokeWidth = 2.2.dp,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .testTag("lyrics_play_buffering_spinner")
                                    )
                                } else {
                                    Icon(
                                        if (isPlaying && isCurrentPlayingTrack) AppIcons.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play or Pause",
                                        tint = MaterialTheme.colors.onPrimary
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { onSeekBy(5000L) }) {
                            Icon(AppIcons.Forward5, contentDescription = "Forward 5s")
                        }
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
                                        val unsynced = lines.indices.filter { lines[it].timeMs == null }.toSet()
                                        if (unsynced.isEmpty()) {
                                            onShowMessage("All lines are already synced.")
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

                // Row 2: Primary Stamp, Add, Multi-Select, Save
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
                            mutateLines(next, nextSelectedFocus = insertedIdx)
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

                // Row 3: Quick Utility Strip OR Multi-Select Batch Action Strip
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
                                label = "Up",
                                icon = AppIcons.ArrowUpward,
                                onClick = {
                                    val (next, newSel) = LyricsEditorOps.moveSelectedLines(lines, multiSelectedIndices, -1)
                                    mutateLines(next, nextSelectedFocus = newSel.minOrNull() ?: selectedLineIdx, nextMultiSelection = newSel)
                                },
                                modifier = Modifier.testTag("sync_batch_up_btn")
                            )
                            EditorCompactActionChip(
                                label = "Down",
                                icon = AppIcons.ArrowDownward,
                                onClick = {
                                    val (next, newSel) = LyricsEditorOps.moveSelectedLines(lines, multiSelectedIndices, +1)
                                    mutateLines(next, nextSelectedFocus = newSel.minOrNull() ?: selectedLineIdx, nextMultiSelection = newSel)
                                },
                                modifier = Modifier.testTag("sync_batch_down_btn")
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
                            label = "Select Verse",
                            icon = AppIcons.SelectAll,
                            enabled = lines.isNotEmpty(),
                            onClick = { selectVerseAt(selectedLineIdx) }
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
                        mutateLines(next, nextSelectedFocus = idx)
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
                        var rowMenuOpen by remember { mutableStateOf(false) }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    when {
                                        isMultiPicked -> ext.primaryContainer.copy(alpha = 0.56f)
                                        isFocused -> ext.primaryContainer.copy(alpha = 0.34f)
                                        isLive -> ext.secondaryContainer.copy(alpha = 0.30f)
                                        else -> Color.Transparent
                                    }
                                )
                                .combinedClickable(
                                    onClick = {
                                        if (multiSelectMode) {
                                            toggleMultiSelection(idx)
                                        } else {
                                            onSelectedLineIdxChange(idx)
                                        }
                                    },
                                    onLongClick = {
                                        if (gesturePrefs.hapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        toggleMultiSelection(idx)
                                    }
                                )
                                .testTag("sync_line_row_$idx")
                        ) {
                            Column(
                                modifier = Modifier.padding(
                                    horizontal = CadenceSpacing.md,
                                    vertical = if (isFocused) CadenceSpacing.sm else 6.dp
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (multiSelectMode) {
                                        CompositionLocalProvider(LocalMinimumInteractiveComponentEnforcement provides false) {
                                            Checkbox(
                                                checked = isMultiPicked,
                                                onCheckedChange = { toggleMultiSelection(idx) },
                                                modifier = Modifier
                                                    .padding(top = 15.dp, end = CadenceSpacing.xs)
                                                    .size(22.dp)
                                                    .testTag("sync_line_checkbox_$idx")
                                            )
                                        }
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .padding(top = 17.dp)
                                                .width(24.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.overline.tabular(),
                                                fontWeight = if (isLive || isFocused) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isLive -> MaterialTheme.colors.primary
                                                    isFocused -> MaterialTheme.colors.onSurface
                                                    else -> ext.subtleText
                                                }
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(4.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        OutlinedTextField(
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
                                            maxLines = 2,
                                            placeholder = { Text("Lyric line or ♪", style = MaterialTheme.typography.body2) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("sync_line_input_$idx")
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        // Interactive Timestamp Pill below input (tap to seek if timed, or stamp if untimed)
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (line.timeMs != null) ext.primaryContainer else ext.tonalSurface,
                                            border = if (line.timeMs == null) BorderStroke(0.8.dp, ext.dividerColor) else null,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    if (multiSelectMode) {
                                                        toggleMultiSelection(idx)
                                                    } else if (line.timeMs != null) {
                                                        onSeekToLine(line)
                                                    } else {
                                                        history.push(lines)
                                                        val m = lines.toMutableList()
                                                        m[idx] = line.copy(timeMs = progressFlow.value.positionMs.coerceAtLeast(0L))
                                                        mutateLines(m, nextSelectedFocus = idx, recordUndo = false)
                                                    }
                                                }
                                                .testTag("sync_line_timestamp_$idx")
                                        ) {
                                            Text(
                                                text = line.timeMs?.let { LrcParser.formatTimestamp(it) } ?: "[--:--.--]",
                                                fontFamily = JetBrainsMonoFamily,
                                                style = MaterialTheme.typography.caption.tabular(),
                                                color = if (line.timeMs != null) MaterialTheme.colors.primary else ext.subtleText,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    if (!isFocused && !multiSelectMode) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(top = 10.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    history.push(lines)
                                                    lastTextEditLineId = null
                                                    val m = lines.toMutableList()
                                                    m[idx] = line.copy(timeMs = progressFlow.value.positionMs.coerceAtLeast(0L))
                                                    onUpdateLines(m)
                                                    onSelectedLineIdxChange(idx)
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    AppIcons.Timer,
                                                    contentDescription = "Stamp this line",
                                                    tint = ext.subtleText,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                            Box {
                                                IconButton(
                                                    onClick = { rowMenuOpen = true },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(Icons.Default.MoreVert, contentDescription = "Line actions", tint = ext.subtleText, modifier = Modifier.size(17.dp))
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
                                                    onMoveUp = {
                                                        val (next, newSel) = LyricsEditorOps.moveSelectedLines(lines, setOf(idx), -1)
                                                        mutateLines(next, nextSelectedFocus = newSel.firstOrNull() ?: idx)
                                                    },
                                                    onMoveDown = {
                                                        val (next, newSel) = LyricsEditorOps.moveSelectedLines(lines, setOf(idx), +1)
                                                        mutateLines(next, nextSelectedFocus = newSel.firstOrNull() ?: idx)
                                                    },
                                                    onInsertAbove = {
                                                        val (next, insIdx) = LyricsEditorOps.insertLineRelative(lines, idx, after = false)
                                                        mutateLines(next, nextSelectedFocus = insIdx)
                                                    },
                                                    onInsertBelow = {
                                                        val (next, insIdx) = LyricsEditorOps.insertLineRelative(lines, idx, after = true)
                                                        mutateLines(next, nextSelectedFocus = insIdx)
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

                            // Focused line fine-tune & quick editing strip
                            if (isFocused && !multiSelectMode) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    TextButton(
                                        onClick = {
                                            history.push(lines)
                                            lastTextEditLineId = null
                                            val m = lines.toMutableList()
                                            m[idx] = line.copy(timeMs = progressFlow.value.positionMs.coerceAtLeast(0L))
                                            onUpdateLines(m)
                                            onSelectedLineIdxChange(idx)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) { SingleLineButtonLabel("Stamp", style = MaterialTheme.typography.caption) }

                                    TextButton(
                                        onClick = {
                                            history.push(lines)
                                            val m = lines.toMutableList()
                                            m[idx] = line.copy(timeMs = ((line.timeMs ?: progressFlow.value.positionMs) - 100L).coerceAtLeast(0L))
                                            onUpdateLines(m)
                                        },
                                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)
                                    ) { SingleLineButtonLabel("-100ms", style = MaterialTheme.typography.caption.tabular()) }

                                    TextButton(
                                        onClick = {
                                            history.push(lines)
                                            val m = lines.toMutableList()
                                            m[idx] = line.copy(timeMs = (line.timeMs ?: progressFlow.value.positionMs) + 100L)
                                            onUpdateLines(m)
                                        },
                                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 4.dp)
                                    ) { SingleLineButtonLabel("+100ms", style = MaterialTheme.typography.caption.tabular()) }

                                    IconButton(
                                        onClick = {
                                            val (next, newSel) = LyricsEditorOps.duplicateSelectedLines(lines, setOf(idx), clearTimestamps = true)
                                            mutateLines(next, nextSelectedFocus = newSel.firstOrNull() ?: idx)
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(AppIcons.ContentCopy, contentDescription = "Duplicate line", modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            val (next, newSel) = LyricsEditorOps.moveSelectedLines(lines, setOf(idx), -1)
                                            mutateLines(next, nextSelectedFocus = newSel.firstOrNull() ?: idx)
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            AppIcons.ArrowUpward,
                                            contentDescription = "Move line up",
                                            tint = if (idx > 0) MaterialTheme.colors.onSurface else ext.subtleText.copy(alpha = 0.3f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        enabled = idx < lines.lastIndex,
                                        onClick = {
                                            val (next, newSel) = LyricsEditorOps.moveSelectedLines(lines, setOf(idx), +1)
                                            mutateLines(next, nextSelectedFocus = newSel.firstOrNull() ?: idx)
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            AppIcons.ArrowDownward,
                                            contentDescription = "Move line down",
                                            tint = if (idx < lines.lastIndex) MaterialTheme.colors.onSurface else ext.subtleText.copy(alpha = 0.3f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val (next, focus) = LyricsEditorOps.deleteSelectedLines(lines, setOf(idx))
                                            mutateLines(next, nextSelectedFocus = focus)
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete line", modifier = Modifier.size(16.dp))
                                    }
                                    Box {
                                        IconButton(
                                            onClick = { rowMenuOpen = true },
                                            modifier = Modifier.size(34.dp)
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
                                            onMoveUp = {
                                                val (next, newSel) = LyricsEditorOps.moveSelectedLines(lines, setOf(idx), -1)
                                                mutateLines(next, nextSelectedFocus = newSel.firstOrNull() ?: idx)
                                            },
                                            onMoveDown = {
                                                val (next, newSel) = LyricsEditorOps.moveSelectedLines(lines, setOf(idx), +1)
                                                mutateLines(next, nextSelectedFocus = newSel.firstOrNull() ?: idx)
                                            },
                                            onInsertAbove = {
                                                val (next, insIdx) = LyricsEditorOps.insertLineRelative(lines, idx, after = false)
                                                mutateLines(next, nextSelectedFocus = insIdx)
                                            },
                                            onInsertBelow = {
                                                val (next, insIdx) = LyricsEditorOps.insertLineRelative(lines, idx, after = true)
                                                mutateLines(next, nextSelectedFocus = insIdx)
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
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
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
        DropdownMenuItem(enabled = idx > 0, onClick = { onDismiss(); onMoveUp() }) { Text("Move Up") }
        DropdownMenuItem(enabled = idx < lineCount - 1, onClick = { onDismiss(); onMoveDown() }) { Text("Move Down") }
        Divider()
        DropdownMenuItem(enabled = hasTimestamp, onClick = { onDismiss(); onClearTime() }) { Text("Clear Timestamp") }
        DropdownMenuItem(onClick = { onDismiss(); onDelete() }) { Text("Delete Line") }
    }
}

@Composable
private fun EditorSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalCadenceTheme.current
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (selected) ext.primaryContainer else Color.Transparent,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.caption.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colors.primary else ext.subtleText,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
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

@Composable
private fun EditorSelectionCheck(
    checked: Boolean,
    onToggle: () -> Unit
) {
    val ext = LocalCadenceTheme.current
    Surface(
        shape = CircleShape,
        color = if (checked) MaterialTheme.colors.primary else Color.Transparent,
        border = if (checked) null else BorderStroke(1.4.dp, ext.subtleText.copy(alpha = 0.65f)),
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .clickable(onClick = onToggle)
    ) {
        if (checked) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colors.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
