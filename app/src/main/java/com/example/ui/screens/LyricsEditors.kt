package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.LrcLine
import com.example.data.lyrics.LrcParser
import com.example.player.PlaybackProgressState
import com.example.ui.components.DragReorderHandle
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SingleLineButtonLabel
import com.example.ui.components.cadencePressScale
import com.example.ui.components.dragReorderItem
import com.example.ui.components.rememberDragReorderListState
import com.example.ui.icons.AppIcons
import com.example.ui.theme.CadenceMotion
import com.example.ui.theme.CadenceRadius
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCadenceTheme
import com.example.ui.theme.LocalIsCompactWidth
import com.example.ui.theme.cadenceButtonElevation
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
}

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
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    val history = remember(trackId) { UndoRedoHistory<String>() }
    var textFieldValue by remember(trackId) { mutableStateOf(TextFieldValue(plainDraft)) }
    var lastCommittedSnapshot by remember(trackId) { mutableStateOf(plainDraft) }
    var plainOverflowOpen by remember { mutableStateOf(false) }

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
        // Single sleek top utility bar
        Surface(color = ext.elevatedSurface, elevation = 0.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$nonEmptyCount lines • $sectionCount verses",
                    style = MaterialTheme.typography.caption.tabular(),
                    color = ext.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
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
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = { undoPlain() },
                    enabled = history.canUndo,
                    modifier = Modifier.size(38.dp).testTag("plain_undo_btn")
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
                    modifier = Modifier.size(38.dp).testTag("plain_redo_btn")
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
                        onClick = { plainOverflowOpen = true },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Writing helpers", modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = plainOverflowOpen, onDismissRequest = { plainOverflowOpen = false }) {
                        DropdownMenuItem(onClick = {
                            plainOverflowOpen = false
                            val (nextVal, wasVerse) = LyricsEditorOps.duplicatePlainSelectionOrVerse(textFieldValue)
                            if (nextVal.text != textFieldValue.text) {
                                history.push(plainDraft)
                                lastCommittedSnapshot = nextVal.text
                                textFieldValue = nextVal
                                onPlainDraftChange(nextVal.text)
                                onShowMessage(if (wasVerse) "Verse duplicated below." else "Duplicated selection.")
                            }
                        }) { Text(if (textFieldValue.selection.length > 0) "Duplicate Selection" else "Duplicate Current Verse") }
                        DropdownMenuItem(onClick = {
                            plainOverflowOpen = false
                            val cur = textFieldValue
                            val pos = cur.selection.max.coerceIn(0, cur.text.length)
                            val prefix = if (pos > 0 && cur.text[pos - 1] != '\n') "\n♪\n" else "♪\n"
                            val nextText = cur.text.substring(0, pos) + prefix + cur.text.substring(pos)
                            val newCursor = pos + prefix.length
                            applyPlainTransform(nextText)
                            textFieldValue = TextFieldValue(nextText, TextRange(newCursor))
                        }) { Text("Insert ♪ Instrumental Break") }
                        DropdownMenuItem(onClick = {
                            plainOverflowOpen = false
                            val cleaned = LyricsEditorOps.stripTimestampsAndCleanPlainText(plainDraft)
                            if (cleaned != plainDraft) {
                                applyPlainTransform(cleaned)
                                onShowMessage("Stripped LRC timestamps & cleaned spacing.")
                            } else {
                                onShowMessage("Lyrics are already clean.")
                            }
                        }) { Text("Clean LRC Timestamps") }
                        DropdownMenuItem(onClick = {
                            plainOverflowOpen = false
                            val capped = LyricsEditorOps.smartCapitalizeLines(plainDraft)
                            if (capped != plainDraft) {
                                applyPlainTransform(capped)
                                onShowMessage("Capitalized line starts.")
                            }
                        }) { Text("Capitalize Line Starts") }
                    }
                }
            }
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        // Borderless Full-Bleed Writing Pad
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colors.surface)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = hPad, vertical = CadenceSpacing.md)
        ) {
            BasicTextField(
                value = textFieldValue,
                onValueChange = { nextVal ->
                    textFieldValue = nextVal
                    if (nextVal.text != plainDraft) {
                        onPlainDraftChange(nextVal.text)
                    }
                },
                textStyle = MaterialTheme.typography.body1.copy(
                    color = MaterialTheme.colors.onSurface,
                    lineHeight = 26.sp
                ),
                cursorBrush = SolidColor(MaterialTheme.colors.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp)
                    .testTag("plain_lyrics_borderless_input"),
                decorationBox = { innerTextField ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (textFieldValue.text.isEmpty()) {
                            Text(
                                text = "Write or paste lyrics directly here…\n\nLeave a blank line between verses, then tap Sync Timeline below.",
                                style = MaterialTheme.typography.body1.copy(lineHeight = 26.sp),
                                color = ext.subtleText.copy(alpha = 0.6f)
                            )
                        }
                        innerTextField()
                    }
                }
            )
        }

        Surface(color = MaterialTheme.colors.surface, elevation = cadenceSurfaceElevation(4.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm)
                ) {
                    OutlinedButton(
                        onClick = onSaveLyrics,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("plain_save_btn")
                    ) {
                        Icon(AppIcons.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("Save", style = MaterialTheme.typography.button)
                    }
                    Button(
                        onClick = { onSyncToTimeline(plainDraft) },
                        shape = MaterialTheme.shapes.small,
                        elevation = cadenceButtonElevation(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1.35f).testTag("plain_sync_timeline_btn")
                    ) {
                        Icon(AppIcons.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        SingleLineButtonLabel("Sync Timeline", style = MaterialTheme.typography.button)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TimelineSyncEditorContent(
    trackId: Long,
    lines: List<LrcLine>,
    selectedLineIdx: Int,
    onSelectedLineIdxChange: (Int) -> Unit,
    activeLineIdx: Int,
    syncListState: LazyListState,
    progressFlow: StateFlow<PlaybackProgressState>,
    onSeekToLine: (LrcLine) -> Unit,
    onUpdateLines: (List<LrcLine>) -> Unit,
    onStampFocusedLine: (Int, Long) -> Int,
    onShiftAll: (Long) -> Unit,
    @Suppress("UNUSED_PARAMETER") onSaveLyrics: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val ext = LocalCadenceTheme.current
    val isCompact = LocalIsCompactWidth.current
    val hPad = if (isCompact) CadenceSpacing.md else CadenceSpacing.lg

    val history = remember(trackId) { UndoRedoHistory<List<LrcLine>>() }
    var lastTextEditLineId by remember(trackId) { mutableStateOf<String?>(null) }
    var headerMenuOpen by remember { mutableStateOf(false) }

    fun mutateLines(
        nextLines: List<LrcLine>,
        nextSelectedFocus: Int = selectedLineIdx,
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
    }

    fun undoSync() {
        val prev = history.undo(lines) ?: return
        lastTextEditLineId = null
        onUpdateLines(prev)
        onSelectedLineIdxChange(selectedLineIdx.coerceIn(0, (prev.size - 1).coerceAtLeast(0)))
    }

    fun redoSync() {
        val next = history.redo(lines) ?: return
        lastTextEditLineId = null
        onUpdateLines(next)
        onSelectedLineIdxChange(selectedLineIdx.coerceIn(0, (next.size - 1).coerceAtLeast(0)))
    }

    fun duplicateVerseRange(verseRange: Set<Int>, sectionLabel: String? = null) {
        val sorted = verseRange.filter { it in lines.indices }.sorted()
        if (sorted.isEmpty()) return
        val lastIdx = sorted.last()
        val insertAt = lastIdx + 1
        val needsBlankBreak = sorted.size > 1 && lines[lastIdx].text.isNotBlank() &&
            lines.getOrNull(insertAt)?.text?.isNotBlank() != false
        val copies = sorted.map { idx ->
            lines[idx].copy(id = LrcParser.nextLineId(), timeMs = null, words = emptyList())
        }
        val out = lines.toMutableList()
        var newStart = insertAt
        if (needsBlankBreak) {
            out.add(insertAt, LrcLine(id = LrcParser.nextLineId(), timeMs = null, text = ""))
            newStart = insertAt + 1
        }
        out.addAll(newStart, copies)
        mutateLines(out, nextSelectedFocus = newStart)
        onShowMessage(sectionLabel ?: "Duplicated verse below.")
    }

    var localLines by remember(trackId) { mutableStateOf(lines) }
    var dragInitialLines by remember(trackId) { mutableStateOf<List<LrcLine>?>(null) }
    var pendingCommitIds by remember(trackId) { mutableStateOf<List<String>?>(null) }
    val syncedCount = remember(lines) { lines.count { it.timeMs != null } }
    val stanzaIndices = remember(localLines) {
        val map = HashMap<Int, Pair<Int, Int>>()
        var sec = 0
        var i = 0
        while (i < localLines.size) {
            if (localLines[i].text.isNotBlank()) {
                sec++
                val start = i
                var count = 0
                while (i < localLines.size && localLines[i].text.isNotBlank()) {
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
    LaunchedEffect(pendingCommitIds) {
        if (pendingCommitIds != null) {
            delay(600L)
            pendingCommitIds = null
        }
    }
    val dragReorderState = rememberDragReorderListState(
        listState = syncListState,
        itemKeys = { localLines.map { it.id } },
        onMove = { from, to ->
            if (from in localLines.indices && to in localLines.indices && from != to) {
                if (dragInitialLines == null) {
                    dragInitialLines = localLines
                }
                val mutable = localLines.toMutableList()
                val moved = mutable.removeAt(from)
                mutable.add(to, moved)
                val nextFocus = when (selectedLineIdx) {
                    from -> to
                    in (from + 1)..to -> selectedLineIdx - 1
                    in to until from -> selectedLineIdx + 1
                    else -> selectedLineIdx
                }
                localLines = mutable
                if (mutable.isNotEmpty()) {
                    onSelectedLineIdxChange(nextFocus.coerceIn(0, mutable.lastIndex))
                }
            }
        },
        onDragEnd = {
            val initial = dragInitialLines
            dragInitialLines = null
            if (initial != null && localLines != initial) {
                history.push(initial)
                lastTextEditLineId = null
                pendingCommitIds = localLines.map { it.id }
                onUpdateLines(localLines)
            }
        }
    )
    LaunchedEffect(lines, dragReorderState.draggingKey) {
        if (dragReorderState.draggingKey == null) {
            val expectedIds = pendingCommitIds
            if (expectedIds == null || lines.map { it.id } == expectedIds) {
                pendingCommitIds = null
                localLines = lines
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Single Sleek Status & Essential Actions Strip
        Surface(color = ext.elevatedSurface, elevation = 0.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = hPad, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LyricsSyncTimestampText(progressFlow = progressFlow)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$syncedCount / ${lines.size} synced",
                        style = MaterialTheme.typography.caption.tabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Tap any line to edit • Drag ≡ to move",
                        style = MaterialTheme.typography.overline,
                        color = ext.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { undoSync() },
                    enabled = history.canUndo,
                    modifier = Modifier.size(38.dp).testTag("sync_undo_btn")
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
                    modifier = Modifier.size(38.dp).testTag("sync_redo_btn")
                ) {
                    Icon(
                        AppIcons.Redo,
                        contentDescription = "Redo",
                        tint = if (history.canRedo) MaterialTheme.colors.onSurface else ext.subtleText.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        val (next, insertedIdx) = LyricsEditorOps.insertLineRelative(
                            lines = lines,
                            anchorIndex = selectedLineIdx,
                            after = true,
                            text = ""
                        )
                        mutateLines(next, nextSelectedFocus = insertedIdx)
                    },
                    modifier = Modifier.size(38.dp).testTag("sync_add_line_btn")
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Add line below",
                        tint = MaterialTheme.colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box {
                    IconButton(
                        onClick = { headerMenuOpen = true },
                        modifier = Modifier.size(38.dp).testTag("sync_tools_menu_btn")
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Timeline actions", modifier = Modifier.size(19.dp))
                    }
                    DropdownMenu(expanded = headerMenuOpen, onDismissRequest = { headerMenuOpen = false }) {
                        DropdownMenuItem(
                            enabled = lines.isNotEmpty(),
                            onClick = {
                                headerMenuOpen = false
                                val (next, insertedIdx) = LyricsEditorOps.insertLineRelative(
                                    lines = lines,
                                    anchorIndex = selectedLineIdx,
                                    after = true,
                                    text = "♪"
                                )
                                mutateLines(next, nextSelectedFocus = insertedIdx)
                            }
                        ) { Text("Insert ♪ Break Below") }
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
                            enabled = lines.size > 1 && syncedCount > 0,
                            onClick = {
                                headerMenuOpen = false
                                mutateLines(LyricsEditorOps.sortLinesByTimestamp(lines), nextSelectedFocus = 0)
                                onShowMessage("Sorted timeline by timestamp.")
                            }
                        ) { Text("Sort Lines by Timestamp") }
                        Divider(color = ext.dividerColor)
                        DropdownMenuItem(
                            enabled = syncedCount > 0,
                            onClick = {
                                headerMenuOpen = false
                                mutateLines(LyricsEditorOps.clearSelectedTimestamps(lines, lines.indices.toSet()))
                                onShowMessage("Cleared all timestamps.")
                            }
                        ) { Text("Clear All Timestamps", color = MaterialTheme.colors.error) }
                    }
                }
            }
        }
        Divider(color = ext.dividerColor, thickness = 0.6.dp)

        // Full-Width Clean Borderless Lyric Timeline
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (lines.isEmpty()) {
                EmptyStateView(
                    title = "No Lines Yet",
                    subtitle = "Add your first lyric line or switch to Plain Text to paste full lyrics.",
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
                    contentPadding = PaddingValues(bottom = CadenceSpacing.xxl)
                ) {
                    itemsIndexed(localLines, key = { _, l -> l.id }, contentType = { _, _ -> "lyric_sync_row" }) { idx, line ->
                        val isFocused = idx == selectedLineIdx
                        val isLive = idx == activeLineIdx
                        val stanzaInfo = stanzaIndices[idx]
                        val isBlankLine = line.text.isBlank()
                        var rowMenuOpen by remember { mutableStateOf(false) }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .dragReorderItem(dragReorderState, line.id)
                        ) {
                            if (stanzaInfo != null && dragReorderState.draggingKey == null) {
                                val (secNum, secCount) = stanzaInfo
                                val verseRange = remember(localLines, idx) {
                                    LyricsEditorOps.findVerseRange(localLines, idx)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(ext.tonalSurface.copy(alpha = 0.55f))
                                        .padding(horizontal = hPad, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "SECTION $secNum • $secCount LINES",
                                        style = MaterialTheme.typography.overline.tabular(),
                                        color = ext.subtleText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "Duplicate Verse",
                                        style = MaterialTheme.typography.caption,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colors.primary,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                duplicateVerseRange(verseRange, "Duplicated Section $secNum below.")
                                            }
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            }

                            if (isBlankLine && !isFocused) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectedLineIdxChange(idx) }
                                        .padding(end = CadenceSpacing.sm, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DragReorderHandle(
                                        reorderState = dragReorderState,
                                        itemKey = line.id,
                                        contentDescription = "Drag to move section break",
                                        modifier = Modifier
                                            .padding(start = 4.dp)
                                            .testTag("sync_drag_handle_$idx")
                                    )
                                    Divider(modifier = Modifier.weight(1f), color = ext.dividerColor)
                                    Text(
                                        text = "  Break  ",
                                        style = MaterialTheme.typography.overline,
                                        color = ext.subtleText
                                    )
                                    Divider(modifier = Modifier.weight(1f), color = ext.dividerColor)
                                    IconButton(
                                        onClick = {
                                            val (next, focus) = LyricsEditorOps.deleteSelectedLines(localLines, setOf(idx))
                                            mutateLines(next, nextSelectedFocus = focus)
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove break", tint = ext.subtleText, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Divider(color = ext.dividerColor, thickness = 0.6.dp)
                            } else {
                                val reduceMotion = ext.isLiteSpeed || ext.config.reducedMotion
                                val rowBgColor by animateColorAsState(
                                    targetValue = when {
                                        isFocused -> ext.primaryContainer.copy(alpha = 0.28f)
                                        isLive -> ext.secondaryContainer.copy(alpha = 0.24f)
                                        else -> MaterialTheme.colors.surface
                                    },
                                    animationSpec = if (reduceMotion) snap() else tween(220, easing = CadenceMotion.DecelCurve),
                                    label = "sync_row_bg"
                                )
                                val focusBarWidth by animateDpAsState(
                                    targetValue = when {
                                        isFocused -> 3.5.dp
                                        isLive -> 2.5.dp
                                        else -> 0.dp
                                    },
                                    animationSpec = if (reduceMotion) snap() else CadenceMotion.crispSpring(),
                                    label = "sync_focus_bar_width"
                                )
                                val rowFocusScale by animateFloatAsState(
                                    targetValue = if (dragReorderState.draggingKey == null && (isFocused || isLive)) 1.012f else 1f,
                                    animationSpec = if (reduceMotion) snap() else CadenceMotion.crispSpring(),
                                    label = "sync_row_scale"
                                )
                                val lineTextColor by animateColorAsState(
                                    targetValue = if (isLive) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                                    animationSpec = if (reduceMotion) snap() else tween(200, easing = CadenceMotion.DecelCurve),
                                    label = "sync_line_text_color"
                                )
                                val stripeColor = if (isLive) MaterialTheme.colors.primary else MaterialTheme.colors.secondary
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            scaleX = rowFocusScale
                                            scaleY = rowFocusScale
                                            transformOrigin = TransformOrigin(0f, 0.5f)
                                        }
                                        .background(rowBgColor)
                                        .drawBehind {
                                            val w = focusBarWidth.toPx()
                                            if (w > 0f) {
                                                drawRect(color = stripeColor, size = Size(w, size.height))
                                            }
                                        }
                                        .clickable { onSelectedLineIdxChange(idx) }
                                        .testTag("sync_line_row_$idx"),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DragReorderHandle(
                                        reorderState = dragReorderState,
                                        itemKey = line.id,
                                        contentDescription = "Drag to reorder line ${idx + 1}",
                                        modifier = Modifier
                                            .padding(start = 4.dp)
                                            .testTag("sync_drag_handle_$idx")
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(
                                                start = 4.dp,
                                                end = CadenceSpacing.sm,
                                                top = if (isFocused) 10.dp else 8.dp,
                                                bottom = if (isFocused) 10.dp else 8.dp
                                            )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(horizontal = 4.dp)
                                            ) {
                                                // Borderless Direct Text Input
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
                                                        color = lineTextColor,
                                                        fontWeight = if (isFocused || isLive) FontWeight.Medium else FontWeight.Normal,
                                                        lineHeight = 22.sp
                                                    ),
                                                    cursorBrush = SolidColor(MaterialTheme.colors.primary),
                                                    maxLines = 3,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .onFocusChanged { focusState ->
                                                            if (focusState.isFocused && selectedLineIdx != idx) {
                                                                onSelectedLineIdxChange(idx)
                                                            }
                                                        }
                                                        .testTag("sync_line_input_$idx"),
                                                    decorationBox = { innerTextField ->
                                                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                                            if (line.text.isEmpty()) {
                                                                Text(
                                                                    text = "Tap to type lyric or ♪…",
                                                                    style = MaterialTheme.typography.body1,
                                                                    color = ext.subtleText.copy(alpha = 0.55f)
                                                                )
                                                            }
                                                            innerTextField()
                                                        }
                                                    }
                                                )

                                                Spacer(Modifier.height(4.dp))

                                                // Tappable Timestamp Pill + Status
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(CadenceRadius.xs),
                                                        color = if (line.timeMs != null) ext.primaryContainer else ext.tonalSurface,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(CadenceRadius.xs))
                                                            .clickable {
                                                                if (line.timeMs != null) {
                                                                    onSeekToLine(line)
                                                                    onSelectedLineIdxChange(idx)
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
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = "#${idx + 1}",
                                                        style = MaterialTheme.typography.overline.tabular(),
                                                        color = ext.subtleText
                                                    )
                                                    AnimatedVisibility(
                                                        visible = isLive,
                                                        enter = if (reduceMotion) androidx.compose.animation.EnterTransition.None else fadeIn(tween(180)) + expandHorizontally(tween(180)),
                                                        exit = if (reduceMotion) androidx.compose.animation.ExitTransition.None else fadeOut(tween(140)) + shrinkHorizontally(tween(140))
                                                    ) {
                                                        Text(
                                                            text = "PLAYING",
                                                            style = MaterialTheme.typography.overline,
                                                            color = MaterialTheme.colors.primary,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            Box {
                                                IconButton(
                                                    onClick = { rowMenuOpen = true },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.MoreVert,
                                                        contentDescription = "Line actions",
                                                        tint = ext.subtleText,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                SyncLineOverflowMenu(
                                                    expanded = rowMenuOpen,
                                                    onDismiss = { rowMenuOpen = false },
                                                    idx = idx,
                                                    lineCount = lines.size,
                                                    hasTimestamp = line.timeMs != null,
                                                    canSplit = line.text.trim().length >= 2,
                                                    onDuplicate = {
                                                        val (next, newSel) = LyricsEditorOps.duplicateSelectedLines(lines, setOf(idx), clearTimestamps = true)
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
                                                    onInsertSectionBreakBelow = {
                                                        val (next, insIdx) = LyricsEditorOps.insertLineRelative(lines, idx, after = true, text = "")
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

                                        // Focused Line Inline Mobile Action Strip
                                        if (isFocused) {
                                            Spacer(Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                EditorCompactActionChip(
                                                    label = if (line.timeMs != null) "Play Line" else "Stamp Here",
                                                    icon = if (line.timeMs != null) Icons.Default.PlayArrow else AppIcons.Timer,
                                                    highlighted = true,
                                                    onClick = {
                                                        if (line.timeMs != null) {
                                                            onSeekToLine(line)
                                                        } else {
                                                            history.push(lines)
                                                            lastTextEditLineId = null
                                                            val m = lines.toMutableList()
                                                            m[idx] = line.copy(timeMs = progressFlow.value.positionMs.coerceAtLeast(0L))
                                                            onUpdateLines(m)
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("sync_focused_stamp_btn")
                                                )
                                                EditorCompactActionChip(
                                                    label = "-0.1s",
                                                    enabled = line.timeMs != null,
                                                    onClick = {
                                                        history.push(lines)
                                                        val m = lines.toMutableList()
                                                        m[idx] = line.copy(timeMs = ((line.timeMs ?: 0L) - 100L).coerceAtLeast(0L))
                                                        onUpdateLines(m)
                                                    }
                                                )
                                                EditorCompactActionChip(
                                                    label = "+0.1s",
                                                    enabled = line.timeMs != null,
                                                    onClick = {
                                                        history.push(lines)
                                                        val m = lines.toMutableList()
                                                        m[idx] = line.copy(timeMs = (line.timeMs ?: 0L) + 100L)
                                                        onUpdateLines(m)
                                                    }
                                                )
                                                EditorCompactActionChip(
                                                    label = "Dup",
                                                    icon = AppIcons.ContentCopy,
                                                    onClick = {
                                                        val (next, newSel) = LyricsEditorOps.duplicateSelectedLines(lines, setOf(idx), clearTimestamps = true)
                                                        mutateLines(next, nextSelectedFocus = newSel.firstOrNull() ?: idx)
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
                                                        label = "Merge Next",
                                                        onClick = {
                                                            val (next, focus) = LyricsEditorOps.mergeLineWithNext(lines, idx)
                                                            mutateLines(next, nextSelectedFocus = focus)
                                                        }
                                                    )
                                                }
                                                EditorCompactActionChip(
                                                    label = "Delete",
                                                    icon = Icons.Default.Delete,
                                                    onClick = {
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

        // Thumb-First Bottom Sync Dock (Right above the global Mini Player)
        if (lines.isNotEmpty()) {
            Surface(color = MaterialTheme.colors.surface, elevation = cadenceSurfaceElevation(4.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Divider(color = ext.dividerColor, thickness = 0.6.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = hPad, vertical = CadenceSpacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                val prev = (selectedLineIdx - 1).coerceAtLeast(0)
                                onSelectedLineIdxChange(prev)
                            },
                            enabled = selectedLineIdx > 0,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .size(width = 48.dp, height = 46.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("sync_prev_line_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Previous line",
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Button(
                            onClick = {
                                history.push(lines)
                                lastTextEditLineId = null
                                val idx = selectedLineIdx.coerceIn(0, lines.lastIndex)
                                val nextIdx = onStampFocusedLine(idx, progressFlow.value.positionMs)
                                onSelectedLineIdxChange(nextIdx)
                            },
                            shape = MaterialTheme.shapes.small,
                            elevation = cadenceButtonElevation(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .cadencePressScale()
                                .testTag("stamp_time_button")
                        ) {
                            Icon(AppIcons.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            SingleLineButtonLabel(
                                text = "STAMP #${selectedLineIdx + 1} & NEXT",
                                style = MaterialTheme.typography.button
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val next = (selectedLineIdx + 1).coerceAtMost(lines.lastIndex)
                                onSelectedLineIdxChange(next)
                            },
                            enabled = selectedLineIdx < lines.lastIndex,
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .size(width = 48.dp, height = 46.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("sync_next_line_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Next line",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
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
    onDuplicate: () -> Unit,
    onInsertAbove: () -> Unit,
    onInsertBelow: () -> Unit,
    onInsertBreakBelow: () -> Unit,
    onInsertSectionBreakBelow: () -> Unit,
    onSplit: () -> Unit,
    onMergeNext: () -> Unit,
    onClearTime: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(onClick = { onDismiss(); onDuplicate() }) { Text("Duplicate Line Below") }
        Divider()
        DropdownMenuItem(onClick = { onDismiss(); onInsertAbove() }) { Text("Insert Line Above") }
        DropdownMenuItem(onClick = { onDismiss(); onInsertBelow() }) { Text("Insert Line Below") }
        DropdownMenuItem(onClick = { onDismiss(); onInsertSectionBreakBelow() }) { Text("Insert Section Break Below") }
        DropdownMenuItem(onClick = { onDismiss(); onInsertBreakBelow() }) { Text("Insert ♪ Break Below") }
        Divider()
        DropdownMenuItem(enabled = canSplit, onClick = { onDismiss(); onSplit() }) { Text("Split Line in Two") }
        DropdownMenuItem(enabled = idx < lineCount - 1, onClick = { onDismiss(); onMergeNext() }) { Text("Merge with Next Line") }
        Divider()
        DropdownMenuItem(enabled = hasTimestamp, onClick = { onDismiss(); onClearTime() }) { Text("Clear Timestamp") }
        DropdownMenuItem(onClick = { onDismiss(); onDelete() }) { Text("Delete Line", color = MaterialTheme.colors.error) }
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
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
