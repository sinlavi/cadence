package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import androidx.media3.common.Player

class CadenceWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            CadenceWidgetUpdater.updateCompactWidget(context, appWidgetManager, appWidgetId)
        }
        CadenceWidgetUpdater.onThemeChanged(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action in HANDLED_ACTIONS) {
            val pending = if (action in ASYNC_ACTIONS) goAsync() else null
            CadenceWidgetUpdater.handleActionBroadcast(context, intent, pending)
        }
    }

    companion object {
        private val ASYNC_ACTIONS = setOf(
            CadenceWidgetUpdater.ACTION_TOGGLE_FAVORITE,
            CadenceWidgetUpdater.ACTION_TOGGLE_SHUFFLE,
            CadenceWidgetUpdater.ACTION_CYCLE_REPEAT,
            CadenceWidgetUpdater.ACTION_SHUFFLE_PLAY_ALL
        )
        private val HANDLED_ACTIONS = ASYNC_ACTIONS + setOf(
            CadenceWidgetUpdater.ACTION_TOGGLE_PLAY,
            CadenceWidgetUpdater.ACTION_NEXT,
            CadenceWidgetUpdater.ACTION_PREV,
            CadenceWidgetUpdater.ACTION_SEEK_BACK,
            CadenceWidgetUpdater.ACTION_SEEK_FORWARD,
            CadenceWidgetUpdater.ACTION_PLAY_QUEUE_INDEX
        )

        fun requestWidgetUpdate(context: Context, player: Player, trackId: Long = -1L) {
            CadenceWidgetUpdater.updateFromPlayer(context, player, trackId)
        }
    }
}

class CadenceMiniWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        CadenceWidgetUpdater.refreshPlaylistsCacheAndPush(context)
        for (appWidgetId in appWidgetIds) {
            CadenceWidgetUpdater.updateMiniWidget(context, appWidgetManager, appWidgetId)
        }
        CadenceWidgetUpdater.onThemeChanged(context)
    }
}

class CadenceLargeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            CadenceWidgetUpdater.updateLargeWidget(context, appWidgetManager, appWidgetId)
        }
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, com.example.R.id.widget_queue_list)
        CadenceWidgetUpdater.onThemeChanged(context)
    }
}

class CadenceArtworkWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            CadenceWidgetUpdater.updateArtworkWidget(context, appWidgetManager, appWidgetId)
        }
        CadenceWidgetUpdater.onThemeChanged(context)
    }
}

class CadenceLyricsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            CadenceWidgetUpdater.updateLyricsWidget(context, appWidgetManager, appWidgetId)
        }
        CadenceWidgetUpdater.onThemeChanged(context)
    }
}

class CadenceShuffleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            CadenceWidgetUpdater.updateShuffleWidget(context, appWidgetManager, appWidgetId)
        }
        CadenceWidgetUpdater.onThemeChanged(context)
    }
}

class CadenceControlsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            CadenceWidgetUpdater.updateControlsWidget(context, appWidgetManager, appWidgetId)
        }
        CadenceWidgetUpdater.onThemeChanged(context)
    }
}
