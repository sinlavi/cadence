package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.FrameMetrics
import android.view.View
import android.view.ViewTreeObserver
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import com.example.ui.CadenceApp
import com.example.ui.theme.AdaptivePerformanceMonitor
import com.example.ui.theme.computeIsLiteSpeedDevice
import com.example.widget.CadenceWidgetUpdater

sealed interface ExternalToolLaunch {
    data class Trimmer(val uri: Uri) : ExternalToolLaunch
    data class Merger(val uris: List<Uri>) : ExternalToolLaunch
}

class MainActivity : ComponentActivity() {

    private var pendingExternalAudioUri by mutableStateOf<Uri?>(null)
    private var pendingExternalToolLaunch by mutableStateOf<ExternalToolLaunch?>(null)
    private var pendingWidgetDestination by mutableStateOf<String?>(null)
    private var isStartupReady by mutableStateOf(false)
    private var frameMetricsListener: Window.OnFrameMetricsAvailableListener? = null
    private val frameMetricsHandler by lazy(LazyThreadSafetyMode.NONE) { Handler(Looper.getMainLooper()) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val contentView: View? = findViewById(android.R.id.content)
            if (contentView != null) {
                frameMetricsHandler.postDelayed({ isStartupReady = true }, 400L)
                contentView.viewTreeObserver.addOnPreDrawListener(
                    object : ViewTreeObserver.OnPreDrawListener {
                        override fun onPreDraw(): Boolean {
                            return if (isStartupReady) {
                                contentView.viewTreeObserver.removeOnPreDrawListener(this)
                                true
                            } else {
                                false
                            }
                        }
                    }
                )
            }
        }
        handleIncomingIntent(intent)
        setContent {
            CadenceApp(
                externalAudioUri = pendingExternalAudioUri,
                onExternalAudioHandled = { pendingExternalAudioUri = null },
                externalToolLaunch = pendingExternalToolLaunch,
                onExternalToolHandled = { pendingExternalToolLaunch = null },
                widgetDestination = pendingWidgetDestination,
                onWidgetDestinationHandled = { pendingWidgetDestination = null },
                onStartupReadyChange = { ready ->
                    if (ready) isStartupReady = true
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P &&
            !computeIsLiteSpeedDevice(this) &&
            frameMetricsListener == null
        ) {
            val listener = Window.OnFrameMetricsAvailableListener { _, frameMetrics, _ ->
                val durationNs = frameMetrics.getMetric(FrameMetrics.TOTAL_DURATION)
                AdaptivePerformanceMonitor.reportFrameDurationNs(durationNs)
            }
            frameMetricsListener = listener
            runCatching { window.addOnFrameMetricsAvailableListener(listener, frameMetricsHandler) }
        }
    }

    override fun onPause() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            frameMetricsListener?.let { listener ->
                runCatching { window.removeOnFrameMetricsAvailableListener(listener) }
                frameMetricsListener = null
            }
        }
        super.onPause()
    }

    override fun onDestroy() {
        frameMetricsHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val componentClass = intent.component?.className.orEmpty()
        val incomingUris = extractIncomingAudioUris(intent)
        when {
            componentClass.endsWith("OpenWithTrimmerAlias") -> {
                val first = incomingUris.firstOrNull()
                if (first != null) {
                    pendingExternalToolLaunch = ExternalToolLaunch.Trimmer(first)
                }
            }
            componentClass.endsWith("OpenWithMergerAlias") -> {
                if (incomingUris.isNotEmpty()) {
                    pendingExternalToolLaunch = ExternalToolLaunch.Merger(incomingUris)
                }
            }
            intent.action == Intent.ACTION_VIEW && intent.data != null -> {
                pendingExternalAudioUri = intent.data
            }
        }
        val widgetDest = intent.getStringExtra(CadenceWidgetUpdater.EXTRA_WIDGET_DESTINATION)
        if (!widgetDest.isNullOrBlank()) {
            pendingWidgetDestination = widgetDest
        }
    }

    private fun extractIncomingAudioUris(intent: Intent): List<Uri> {
        val collected = LinkedHashSet<Uri>()
        intent.data?.let { collected += it }
        IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let {
            collected += it
        }
        IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.forEach {
            if (it != null) collected += it
        }
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let { collected += it }
            }
        }
        return collected.toList()
    }
}
