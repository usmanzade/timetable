package com.usmanzade.timetable.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.usmanzade.timetable.R

class LessonsRemoteService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = Factory(
        context = applicationContext,
        id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID),
    )

    private class Factory(private val context: Context, private val id: Int) : RemoteViewsFactory {
        private var items: List<WidgetItem> = emptyList()

        override fun onCreate() = Unit
        override fun onDestroy() = Unit

        override fun onDataSetChanged() {
            items = WidgetData.items(context, id)
        }

        override fun getCount(): Int = items.size

        override fun getViewAt(position: Int): RemoteViews =
            items.getOrNull(position)?.let { WidgetData.view(context, it) }
                ?: RemoteViews(context.packageName, R.layout.widget_item)

        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount(): Int = 1
        override fun getItemId(position: Int): Long = position.toLong()
        override fun hasStableIds(): Boolean = false
    }
}
