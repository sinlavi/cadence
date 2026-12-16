package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.ui.theme.CadenceSpacing
import com.example.ui.theme.LocalCadenceTheme
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

data class GesturePrefsState(
    val swipeTrackRowActions: Boolean = true,
    val swipeCollectionRowActions: Boolean = true,
    val swipeLibraryTabs: Boolean = true,
    val doubleTapHeaderScrollTop: Boolean = true,
    val doubleTapSliderReset: Boolean = true,
    val pinchLyricsZoom: Boolean = true,
    val hapticFeedback: Boolean = true,
    val storyEdgeTapNav: Boolean = true,
    val miniPlayerDoubleTapPlayPause: Boolean = true,
    val miniPlayerSwipeDownQueue: Boolean = true,
    val playerCoverEdgeDoubleTapSeek: Boolean = true,
    val playerMetadataGestures: Boolean = true,
    val quickSwipeQueueActions: Boolean = true,
    val pinchGridColumns: Boolean = true,
    val pinchCoverFocusZoom: Boolean = true,
    val cardQuickGestures: Boolean = true,
    val miniBarAdvancedGestures: Boolean = true
)

val LocalGesturePrefs = staticCompositionLocalOf { GesturePrefsState() }

/**
 * Scroll-safe GPU press-scale feedback that never blocks parent clicks or LazyColumn scrolling.
 * Implemented directly as a @Composable Modifier extension (zero Modifier.composed overhead).
 */
@Composable
fun Modifier.cadencePressScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.982f
): Modifier {
    val ext = LocalCadenceTheme.current
    val active = enabled && !ext.isLiteSpeed && !ext.config.reducedMotion
    if (!active) return this
    val scaleAnim = remember { Animatable(1f) }
    return this
        .pointerInput(pressedScale) {
            kotlinx.coroutines.coroutineScope {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val downAnimJob = launch {
                        scaleAnim.animateTo(
                            targetValue = pressedScale,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
                        )
                    }
                    waitForUpOrCancellation()
                    downAnimJob.cancel()
                    launch {
                        scaleAnim.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
                        )
                    }
                }
            }
        }
        .graphicsLayer {
            val s = scaleAnim.value
            scaleX = s
            scaleY = s
        }
}

/**
 * Double-tap handler suited for screen top bars, section headers, and tab headers (e.g. scroll to top).
 */
@Composable
fun Modifier.cadenceDoubleTapHeaderToTop(
    enabled: Boolean = true,
    hapticEnabled: Boolean = true,
    hapticFeedback: Boolean = hapticEnabled,
    onDoubleTapToTop: (() -> Unit)? = null,
    onDoubleTap: () -> Unit = { onDoubleTapToTop?.invoke() }
): Modifier {
    if (!enabled) return this
    val haptic = LocalHapticFeedback.current
    val currentAction by rememberUpdatedState(onDoubleTapToTop ?: onDoubleTap)
    return this.pointerInput(enabled, hapticFeedback) {
        detectTapGestures(
            onDoubleTap = {
                if (hapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                currentAction()
            }
        )
    }
}

/**
 * Double-tap handler for EQ bands, speed/pitch, preamp, balance, and trim sliders to reset defaults.
 */
@Composable
fun Modifier.cadenceSliderDoubleTapReset(
    enabled: Boolean = true,
    hapticEnabled: Boolean = true,
    onReset: () -> Unit
): Modifier {
    if (!enabled) return this
    val haptic = LocalHapticFeedback.current
    val currentReset by rememberUpdatedState(onReset)
    return this.pointerInput(enabled, hapticEnabled) {
        detectTapGestures(
            onDoubleTap = {
                if (hapticEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                currentReset()
            }
        )
    }
}

/**
 * Scroll-safe horizontal swipe between tabs or sub-pages (e.g. Queue vs History, Lyrics View vs Edit).
 */
@Composable
fun Modifier.cadenceHorizontalTabSwipe(
    enabled: Boolean = true,
    canSwipe: () -> Boolean = { true },
    hapticEnabled: Boolean = true,
    thresholdDp: Dp = 64.dp,
    onSwipeNext: () -> Unit,
    onSwipePrevious: () -> Unit
): Modifier {
    if (!enabled) return this
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val thresholdPx = with(density) { thresholdDp.toPx() }
    val curCanSwipe by rememberUpdatedState(canSwipe)
    val curNext by rememberUpdatedState(onSwipeNext)
    val curPrev by rememberUpdatedState(onSwipePrevious)
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var swipeActive by remember { mutableStateOf(false) }
    return this.pointerInput(enabled, hapticEnabled, thresholdPx) {
        detectHorizontalDragGestures(
            onDragStart = {
                swipeActive = curCanSwipe()
                dragAccumX = 0f
            },
            onHorizontalDrag = { _, delta ->
                if (swipeActive && curCanSwipe()) {
                    dragAccumX += delta
                } else {
                    swipeActive = false
                    dragAccumX = 0f
                }
            },
            onDragEnd = {
                if (swipeActive && curCanSwipe()) {
                    if (dragAccumX <= -thresholdPx) {
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        curNext()
                    } else if (dragAccumX >= thresholdPx) {
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        curPrev()
                    }
                }
                swipeActive = false
                dragAccumX = 0f
            },
            onDragCancel = {
                swipeActive = false
                dragAccumX = 0f
            }
        )
    }
}

/**
 * Pinch-to-resize grid columns smoothly across Songs, Albums, Artists, Collections, and Smart Mixes.
 * Triggers step +1 (pinch out -> fewer/bigger tiles, or pinch in -> more dense columns).
 */
@Composable
fun Modifier.cadencePinchGridColumns(
    enabled: Boolean = true,
    hapticEnabled: Boolean = true,
    onStepColumns: (delta: Int) -> Unit
): Modifier {
    if (!enabled) return this
    val haptic = LocalHapticFeedback.current
    val curStep by rememberUpdatedState(onStepColumns)
    return this.pointerInput(enabled, hapticEnabled) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            var scaleAccum = 1f
            var fired = false
            while (true) {
                val event = awaitPointerEvent()
                val activeCount = event.changes.count { it.pressed }
                if (activeCount >= 2 && !fired) {
                    val zoom = event.calculateZoom()
                    if (zoom != 1f) {
                        scaleAccum *= zoom
                        if (scaleAccum >= 1.24f) {
                            fired = true
                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            curStep(-1) // zoom in -> larger cards (fewer columns)
                        } else if (scaleAccum <= 0.78f) {
                            fired = true
                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            curStep(+1) // pinch in -> denser grid (more columns)
                        }
                        event.changes.forEach { it.consume() }
                    }
                }
                if (event.changes.none { it.pressed }) break
            }
        }
    }
}

@Stable
class FocusZoomOverlayState {
    var activeEntry by mutableStateOf<FocusZoomOverlayEntry?>(null)
        internal set

    fun setActive(entry: FocusZoomOverlayEntry) {
        activeEntry = entry
    }

    fun clearIfOwner(token: Any) {
        if (activeEntry?.token === token) {
            activeEntry = null
        }
    }
}

class FocusZoomOverlayEntry(
    val token: Any,
    val layer: GraphicsLayer,
    val coords: LayoutCoordinates,
    val scaleAnim: Animatable<Float, AnimationVector1D>,
    val panXAnim: Animatable<Float, AnimationVector1D>,
    val panYAnim: Animatable<Float, AnimationVector1D>
)

val LocalFocusZoomOverlayHost = compositionLocalOf<FocusZoomOverlayState?> { null }

/**
 * Root-level overlay host that renders any active pinch-zoomed artwork/avatar uncropped above all
 * app bars, lists, grids, sheets, and player controls at exact screen coordinates.
 */
@Composable
fun FocusZoomOverlayHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val state = remember { FocusZoomOverlayState() }
    var hostCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    CompositionLocalProvider(LocalFocusZoomOverlayHost provides state) {
        Box(
            modifier = modifier.onGloballyPositioned { hostCoords = it }
        ) {
            content()
            val entry = state.activeEntry
            val rootCoords = hostCoords
            if (entry != null && rootCoords != null && rootCoords.isAttached) {
                val itemCoords = entry.coords
                if (itemCoords.isAttached) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(200f)
                    ) {
                        val s = entry.scaleAnim.value
                        if (s <= 1.002f) return@Canvas
                        val scrimAlpha = ((s - 1f) / 0.85f).coerceIn(0f, 1f) * 0.48f
                        if (scrimAlpha > 0.001f) {
                            drawRect(color = Color.Black.copy(alpha = scrimAlpha))
                        }
                        if (!itemCoords.isAttached || !rootCoords.isAttached) return@Canvas
                        val origin = rootCoords.localPositionOf(itemCoords, Offset.Zero)
                        val w = itemCoords.size.width.toFloat()
                        val h = itemCoords.size.height.toFloat()
                        if (w > 0f && h > 0f) {
                            withTransform({
                                translate(
                                    left = origin.x + entry.panXAnim.value,
                                    top = origin.y + entry.panYAnim.value
                                )
                                scale(
                                    scaleX = s,
                                    scaleY = s,
                                    pivot = Offset(w / 2f, h / 2f)
                                )
                            }) {
                                drawLayer(entry.layer)
                            }
                        }
                    }
                }
            }
        }
    }
}

private class FocusZoomGestureHolder(
    var coords: LayoutCoordinates? = null,
    var springJob: Job? = null,
    var isRegistered: Boolean = false,
    var scale: Animatable<Float, AnimationVector1D>? = null,
    var panX: Animatable<Float, AnimationVector1D>? = null,
    var panY: Animatable<Float, AnimationVector1D>? = null
)

/**
 * Multi-touch pinch-to-zoom focus on cover artwork (inline thumbnails, hero covers, Popup, Lockscreen).
 * Leaves 1-finger taps, long-presses, and vertical/horizontal scrolls untouched; engages smoothly on >= 2 fingers,
 * anchors zoom precisely around the pinch focal centroid, renders over all UI via [FocusZoomOverlayHost],
 * and springs right back to 1.0f as soon as the user lets go.
 */
@Composable
fun Modifier.cadenceSpringBackFocusZoom(
    enabled: Boolean = true,
    hapticEnabled: Boolean = true,
    maxScale: Float = 3.8f,
    maxPanPx: Float = 260f,
    externalScale: Animatable<Float, AnimationVector1D>? = null,
    externalPanX: Animatable<Float, AnimationVector1D>? = null,
    externalPanY: Animatable<Float, AnimationVector1D>? = null,
    applyGraphicsTransform: Boolean = true,
    allowInLiteSpeed: Boolean = false
): Modifier {
    if (!enabled) return this
    val ext = LocalCadenceTheme.current
    if (!allowInLiteSpeed && (ext.isLiteSpeed || ext.config.reducedMotion)) return this
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val hostState = LocalFocusZoomOverlayHost.current
    val ownerToken = remember { Any() }
    val holder = remember { FocusZoomGestureHolder() }
    if (externalScale != null) holder.scale = externalScale
    if (externalPanX != null) holder.panX = externalPanX
    if (externalPanY != null) holder.panY = externalPanY

    // Defer GraphicsLayer and Animatable creation until a pinch gesture actually starts (avoids
    // allocating and recording offscreen layers for every visible row/card thumbnail during scroll).
    var isZoomEngaged by remember(externalScale) { mutableStateOf(externalScale != null) }
    val capturedLayer = if (hostState != null && isZoomEngaged) rememberGraphicsLayer() else null
    val effectiveMaxPanPx = max(maxPanPx, with(density) { 280.dp.toPx() })

    if (isZoomEngaged && hostState != null) {
        DisposableEffect(hostState) {
            onDispose {
                holder.isRegistered = false
                hostState.clearIfOwner(ownerToken)
            }
        }
    }

    fun ensureAnimatables(): Triple<Animatable<Float, AnimationVector1D>, Animatable<Float, AnimationVector1D>, Animatable<Float, AnimationVector1D>> {
        val s = holder.scale ?: Animatable(1f).also { holder.scale = it }
        val px = holder.panX ?: Animatable(0f).also { holder.panX = it }
        val py = holder.panY ?: Animatable(0f).also { holder.panY = it }
        return Triple(s, px, py)
    }

    fun registerWithHost(coords: LayoutCoordinates?, layer: GraphicsLayer?) {
        val activeHost = hostState ?: return
        val activeLayer = layer ?: return
        val attachedCoords = coords?.takeIf { it.isAttached } ?: return
        val (s, px, py) = ensureAnimatables()
        holder.isRegistered = true
        activeHost.setActive(
            FocusZoomOverlayEntry(
                token = ownerToken,
                layer = activeLayer,
                coords = attachedCoords,
                scaleAnim = s,
                panXAnim = px,
                panYAnim = py
            )
        )
    }

    fun clearFromHost() {
        holder.isRegistered = false
        hostState?.clearIfOwner(ownerToken)
    }

    fun springBack() {
        val s = holder.scale ?: return
        val px = holder.panX ?: return
        val py = holder.panY ?: return
        holder.springJob?.cancel()
        holder.springJob = scope.launch {
            try {
                if (ext.isLiteSpeed || ext.config.reducedMotion) {
                    s.snapTo(1f)
                    px.snapTo(0f)
                    py.snapTo(0f)
                } else {
                    val spec = spring<Float>(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
                    coroutineScope {
                        launch { s.animateTo(1f, spec) }
                        launch { px.animateTo(0f, spec) }
                        launch { py.animateTo(0f, spec) }
                    }
                }
            } finally {
                if (s.value <= 1.002f) {
                    clearFromHost()
                    if (externalScale == null) {
                        isZoomEngaged = false
                    }
                }
            }
        }
    }

    val currentLayer by rememberUpdatedState(capturedLayer)
    val currentHaptic by rememberUpdatedState(hapticEnabled)
    val currentMaxScale by rememberUpdatedState(maxScale)
    val currentMaxPanPx by rememberUpdatedState(effectiveMaxPanPx)

    return this
        .onGloballyPositioned { coords ->
            holder.coords = coords
            if (holder.isRegistered && (holder.scale?.value ?: 1f) > 1.002f) {
                registerWithHost(coords, currentLayer)
            }
        }
        .then(
            if (hostState == null && applyGraphicsTransform && isZoomEngaged) {
                Modifier.zIndex(if ((holder.scale?.value ?: 1f) > 1.02f) 24f else 0f)
            } else Modifier
        )
        .pointerInput(ownerToken, hostState) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var wasPinching = false
                var didHaptic = false
                var didSpringBack = false
                fun finishSpringBack() {
                    if (!didSpringBack) {
                        didSpringBack = true
                        springBack()
                    }
                }
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        var activeCount = 0
                        for (i in event.changes.indices) {
                            if (event.changes[i].pressed) activeCount++
                        }
                        if (activeCount >= 2) {
                            if (!isZoomEngaged) {
                                isZoomEngaged = true
                            }
                            val (s, px, py) = ensureAnimatables()
                            wasPinching = true
                            didSpringBack = false
                            holder.springJob?.cancel()
                            if (!didHaptic && currentHaptic) {
                                didHaptic = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            val prevScale = s.value
                            val prevPanX = px.value
                            val prevPanY = py.value
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            val prevCentroid = event.calculateCentroid(useCurrent = false)
                            val nextScale = (prevScale * zoom).coerceIn(1f, currentMaxScale)
                            val appliedZoom = nextScale / prevScale.coerceAtLeast(0.001f)
                            val ramp = ((nextScale - 1f) / 0.35f).coerceIn(0f, 1f)
                            val maxPan = currentMaxPanPx
                            val boundX = size.width * (nextScale - 1f) * 0.5f + maxPan * ramp
                            val boundY = size.height * (nextScale - 1f) * 0.5f + maxPan * ramp
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val focal = if (prevCentroid.isSpecified) prevCentroid - center else Offset.Zero
                            val rawX = prevPanX * appliedZoom + focal.x * (1f - appliedZoom) + pan.x
                            val rawY = prevPanY * appliedZoom + focal.y * (1f - appliedZoom) + pan.y
                            val nextX = if (nextScale <= 1.002f) 0f else rawX.coerceIn(-boundX, boundX)
                            val nextY = if (nextScale <= 1.002f) 0f else rawY.coerceIn(-boundY, boundY)
                            scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                s.snapTo(nextScale)
                                px.snapTo(nextX)
                                py.snapTo(nextY)
                            }
                            if (nextScale > 1.002f) {
                                registerWithHost(holder.coords, currentLayer)
                            } else {
                                clearFromHost()
                            }
                            event.changes.forEach { it.consume() }
                        } else if (wasPinching) {
                            val s = holder.scale
                            val px = holder.panX
                            val py = holder.panY
                            if (activeCount == 0) {
                                finishSpringBack()
                                break
                            } else {
                                if (s != null && px != null && py != null && s.value > 1.002f) {
                                    val pan = event.calculatePan()
                                    val ramp = ((s.value - 1f) / 0.35f).coerceIn(0f, 1f)
                                    val maxPan = currentMaxPanPx
                                    val boundX = size.width * (s.value - 1f) * 0.5f + maxPan * ramp
                                    val boundY = size.height * (s.value - 1f) * 0.5f + maxPan * ramp
                                    val nextX = (px.value + pan.x).coerceIn(-boundX, boundX)
                                    val nextY = (py.value + pan.y).coerceIn(-boundY, boundY)
                                    scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                        px.snapTo(nextX)
                                        py.snapTo(nextY)
                                    }
                                    registerWithHost(holder.coords, currentLayer)
                                }
                                // Consume trailing finger lift/pan after a pinch so clickable parents don't accidentally fire
                                event.changes.forEach { it.consume() }
                            }
                        }
                        if (event.changes.none { it.pressed }) {
                            if (wasPinching || (holder.scale?.value ?: 1f) > 1.002f) {
                                finishSpringBack()
                            }
                            break
                        }
                    }
                } finally {
                    if (wasPinching || (holder.scale?.value ?: 1f) > 1.002f) {
                        finishSpringBack()
                    }
                }
            }
        }
        .drawWithContent {
            val activeLayer = capturedLayer
            if (isZoomEngaged && hostState != null && activeLayer != null) {
                activeLayer.record {
                    this@drawWithContent.drawContent()
                }
                val isHosted = hostState.activeEntry?.token === ownerToken && (holder.scale?.value ?: 1f) > 1.002f
                if (!isHosted) {
                    drawLayer(activeLayer)
                }
            } else {
                drawContent()
            }
        }
        .then(
            if (hostState == null && applyGraphicsTransform && isZoomEngaged) {
                Modifier.graphicsLayer {
                    scaleX = holder.scale?.value ?: 1f
                    scaleY = holder.scale?.value ?: 1f
                    translationX = holder.panX?.value ?: 0f
                    translationY = holder.panY?.value ?: 0f
                }
            } else Modifier
        )
}

/**
 * Lightweight double-tap gesture helper for cards, chips, badges, transport buttons, and info strips.
 */
@Composable
fun Modifier.cadenceQuickDoubleTap(
    enabled: Boolean = true,
    hapticEnabled: Boolean = true,
    onDoubleTap: () -> Unit
): Modifier {
    if (!enabled) return this
    val haptic = LocalHapticFeedback.current
    val curAction by rememberUpdatedState(onDoubleTap)
    return this.pointerInput(enabled, hapticEnabled) {
        detectTapGestures(
            onDoubleTap = {
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                curAction()
            }
        )
    }
}

/**
 * Lightweight long-press helper for secondary/hidden inspection gestures without replacing existing click targets.
 */
@Composable
fun Modifier.cadenceHoldToInspect(
    enabled: Boolean = true,
    hapticEnabled: Boolean = true,
    onLongPress: () -> Unit
): Modifier {
    if (!enabled) return this
    val haptic = LocalHapticFeedback.current
    val curAction by rememberUpdatedState(onLongPress)
    return this.pointerInput(enabled, hapticEnabled) {
        detectTapGestures(
            onLongPress = {
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                curAction()
            }
        )
    }
}

/**
 * Lightweight horizontal swipe gesture helper for cards, mini strips, pills, and compact panels.
 */
@Composable
fun Modifier.cadenceQuickSwipeHorizontal(
    enabled: Boolean = true,
    hapticEnabled: Boolean = true,
    thresholdDp: Dp = 56.dp,
    onSwipeLeft: (() -> Unit)? = null,
    onSwipeRight: (() -> Unit)? = null
): Modifier {
    if (!enabled || (onSwipeLeft == null && onSwipeRight == null)) return this
    val haptic = LocalHapticFeedback.current
    val thresholdPx = with(LocalDensity.current) { thresholdDp.toPx() }
    val curLeft by rememberUpdatedState(onSwipeLeft)
    val curRight by rememberUpdatedState(onSwipeRight)
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    return this.pointerInput(enabled, hapticEnabled, thresholdPx, curLeft != null, curRight != null) {
        detectHorizontalDragGestures(
            onDragStart = { dragAccumX = 0f },
            onHorizontalDrag = { _, delta -> dragAccumX += delta },
            onDragEnd = {
                if (dragAccumX <= -thresholdPx && curLeft != null) {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    curLeft?.invoke()
                } else if (dragAccumX >= thresholdPx && curRight != null) {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    curRight?.invoke()
                }
                dragAccumX = 0f
            },
            onDragCancel = { dragAccumX = 0f }
        )
    }
}

/**
 * Lightweight vertical swipe gesture helper for dismiss/expand handles, player panels, and seek pills.
 */
@Composable
fun Modifier.cadenceQuickSwipeVertical(
    enabled: Boolean = true,
    hapticEnabled: Boolean = true,
    thresholdDp: Dp = 56.dp,
    onSwipeUp: (() -> Unit)? = null,
    onSwipeDown: (() -> Unit)? = null
): Modifier {
    if (!enabled || (onSwipeUp == null && onSwipeDown == null)) return this
    val haptic = LocalHapticFeedback.current
    val thresholdPx = with(LocalDensity.current) { thresholdDp.toPx() }
    val curUp by rememberUpdatedState(onSwipeUp)
    val curDown by rememberUpdatedState(onSwipeDown)
    var dragAccumY by remember { mutableFloatStateOf(0f) }
    return this.pointerInput(enabled, hapticEnabled, thresholdPx, curUp != null, curDown != null) {
        detectVerticalDragGestures(
            onDragStart = { dragAccumY = 0f },
            onVerticalDrag = { _, delta -> dragAccumY += delta },
            onDragEnd = {
                if (dragAccumY <= -thresholdPx && curUp != null) {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    curUp?.invoke()
                } else if (dragAccumY >= thresholdPx && curDown != null) {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    curDown?.invoke()
                }
                dragAccumY = 0f
            },
            onDragCancel = { dragAccumY = 0f }
        )
    }
}

data class RowSwipeAction(
    val label: String,
    val icon: ImageVector,
    val tintColor: Color,
    val backgroundColor: Color,
    val onTrigger: () -> Unit
)

/**
 * Full-width, scroll-safe horizontal swipe container for track/collection/playlist/queue rows.
 * Only engages when horizontal pointer motion exceeds vertical motion by > 1.35x after touch slop,
 * keeping vertical LazyColumn scrolling buttery smooth.
 */
@Composable
fun SwipeableRowContainer(
    enabled: Boolean,
    hapticEnabled: Boolean = true,
    swipeRightAction: RowSwipeAction? = null,
    swipeLeftAction: RowSwipeAction? = null,
    thresholdDp: Dp = 76.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!enabled || (swipeRightAction == null && swipeLeftAction == null)) {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
        return
    }

    val ext = LocalCadenceTheme.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val thresholdPx = with(density) { thresholdDp.toPx() }
    val maxDragPx = with(density) { 116.dp.toPx() }
    val offsetX = remember { Animatable(0f) }

    val currentRight by rememberUpdatedState(swipeRightAction)
    val currentLeft by rememberUpdatedState(swipeLeftAction)

    val swipeDirection by remember(currentRight, currentLeft) {
        androidx.compose.runtime.derivedStateOf {
            val v = offsetX.value
            when {
                v > 4f && currentRight != null -> 1
                v < -4f && currentLeft != null -> -1
                else -> 0
            }
        }
    }

    val isSwiping by remember {
        androidx.compose.runtime.derivedStateOf { offsetX.value != 0f }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (isSwiping) Modifier.clipToBounds() else Modifier)
    ) {
        if (swipeDirection != 0) {
            val isRightSwipe = swipeDirection > 0
            val activeAction = if (isRightSwipe) currentRight else currentLeft
            if (activeAction != null) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            val p = (abs(offsetX.value) / thresholdPx).coerceIn(0f, 1f)
                            alpha = 0.25f + 0.65f * p
                        }
                        .background(activeAction.backgroundColor)
                        .padding(horizontal = CadenceSpacing.lg),
                    contentAlignment = if (isRightSwipe) Alignment.CenterStart else Alignment.CenterEnd
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CadenceSpacing.sm),
                        modifier = Modifier.graphicsLayer {
                            val p = (abs(offsetX.value) / thresholdPx).coerceIn(0f, 1f)
                            val s = 0.88f + 0.16f * p
                            scaleX = s
                            scaleY = s
                            alpha = 0.45f + 0.55f * p
                        }
                    ) {
                        if (isRightSwipe) {
                            Icon(
                                imageVector = activeAction.icon,
                                contentDescription = activeAction.label,
                                tint = activeAction.tintColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = activeAction.label,
                                style = MaterialTheme.typography.caption,
                                fontWeight = FontWeight.SemiBold,
                                color = activeAction.tintColor
                            )
                        } else {
                            Text(
                                text = activeAction.label,
                                style = MaterialTheme.typography.caption,
                                fontWeight = FontWeight.SemiBold,
                                color = activeAction.tintColor
                            )
                            Icon(
                                imageVector = activeAction.icon,
                                contentDescription = activeAction.label,
                                tint = activeAction.tintColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(enabled, hapticEnabled, currentRight != null, currentLeft != null) {
                    val touchSlop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var totalDx = 0f
                        var totalDy = 0f
                        var horizontalLocked = false
                        var verticalAborted = false
                        var crossedThreshold = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (horizontalLocked) {
                                    val finalOffset = offsetX.value
                                    val triggeredRight = finalOffset >= thresholdPx && currentRight != null
                                    val triggeredLeft = finalOffset <= -thresholdPx && currentLeft != null
                                    if (triggeredRight) {
                                        currentRight?.onTrigger?.invoke()
                                    } else if (triggeredLeft) {
                                        currentLeft?.onTrigger?.invoke()
                                    }
                                    scope.launch {
                                        if (ext.isLiteSpeed || ext.config.reducedMotion) {
                                            offsetX.snapTo(0f)
                                        } else {
                                            offsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.78f,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            )
                                        }
                                    }
                                }
                                break
                            }

                            if (!horizontalLocked && change.isConsumed) {
                                verticalAborted = true
                                break
                            }

                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y

                            if (!horizontalLocked && !verticalAborted) {
                                if (event.changes.count { it.pressed } >= 2) {
                                    verticalAborted = true
                                } else if (abs(totalDy) > touchSlop && abs(totalDy) >= abs(totalDx)) {
                                    verticalAborted = true
                                } else if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy) * 1.35f) {
                                    val wantsRight = totalDx > 0f && currentRight != null
                                    val wantsLeft = totalDx < 0f && currentLeft != null
                                    if (wantsRight || wantsLeft) {
                                        horizontalLocked = true
                                    } else {
                                        verticalAborted = true
                                    }
                                }
                            }

                            if (verticalAborted) break

                            if (horizontalLocked) {
                                change.consume()
                                val next = (offsetX.value + delta.x).let { raw ->
                                    val min = if (currentLeft != null) -maxDragPx else 0f
                                    val max = if (currentRight != null) maxDragPx else 0f
                                    raw.coerceIn(min, max)
                                }
                                val nowCrossed = abs(next) >= thresholdPx
                                if (nowCrossed && !crossedThreshold) {
                                    crossedThreshold = true
                                    if (hapticEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                } else if (!nowCrossed) {
                                    crossedThreshold = false
                                }
                                scope.launch(start = CoroutineStart.UNDISPATCHED) { offsetX.snapTo(next) }
                            }
                        }
                    }
                }
                .then(
                    if (isSwiping) {
                        Modifier.graphicsLayer {
                            translationX = offsetX.value
                        }
                    } else Modifier
                )
        ) {
            content()
        }
    }
}
