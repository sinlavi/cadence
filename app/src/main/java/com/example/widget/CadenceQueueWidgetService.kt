package com.example.widget

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.graphics.ColorUtils
import com.example.R

class CadenceQueueWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return QueueRemoteViewsFactory(applicationContext)
    }
}

private class QueueRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<WidgetQueueRow> = emptyList()
    private var palette: WidgetThemePalette = CadenceWidgetUpdater.resolvePalette(context)

    override fun onCreate() {
        refreshData()
    }

    override fun onDataSetChanged() {
        refreshData()
    }

    private fun refreshData() {
        items = CadenceWidgetUpdater.snapshot.queueItems
        palette = CadenceWidgetUpdater.resolvePalette(context)
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews? {
        val row = items.getOrNull(position) ?: return null
        val views = RemoteViews(context.packageName, R.layout.widget_queue_item)

        val numberColor = if (row.isCurrent) palette.primaryArgb else palette.textSecondaryArgb
        val titleColor = if (row.isCurrent) palette.primaryArgb else palette.textPrimaryArgb
        val dividerColor = ColorUtils.setAlphaComponent(palette.textSecondaryArgb, 0x26)

        views.setTextViewText(R.id.widget_queue_item_number, "${row.index + 1}")
        views.setTextColor(R.id.widget_queue_item_number, numberColor)

        views.setTextViewText(R.id.widget_queue_item_title, row.title)
        views.setTextColor(R.id.widget_queue_item_title, titleColor)

        views.setTextViewText(
            R.id.widget_queue_item_artist,
            row.artist.ifBlank { "Unknown Artist" }
        )
        views.setTextColor(R.id.widget_queue_item_artist, palette.textSecondaryArgb)

        if (row.durationText.isNotBlank()) {
            views.setViewVisibility(R.id.widget_queue_item_duration, View.VISIBLE)
            views.setTextViewText(R.id.widget_queue_item_duration, row.durationText)
            views.setTextColor(R.id.widget_queue_item_duration, palette.textSecondaryArgb)
        } else {
            views.setViewVisibility(R.id.widget_queue_item_duration, View.GONE)
        }

        views.setInt(R.id.widget_queue_item_divider, "setColorFilter", dividerColor)

        val fillInIntent = Intent().apply {
            putExtra(CadenceWidgetUpdater.EXTRA_QUEUE_INDEX, row.index)
        }
        views.setOnClickFillInIntent(R.id.widget_queue_item_root, fillInIntent)
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long {
        val row = items.getOrNull(position) ?: return position.toLong()
        return if (row.trackId > 0L) (row.trackId * 1000L + row.index) else row.index.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
