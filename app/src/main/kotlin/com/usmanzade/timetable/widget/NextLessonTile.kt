package com.usmanzade.timetable.widget

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.R
import com.usmanzade.timetable.Tr
import com.usmanzade.timetable.countdown
import com.usmanzade.timetable.data.Lesson
import com.usmanzade.timetable.data.SpbuTime
import com.usmanzade.timetable.remaining
import com.usmanzade.timetable.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class NextLessonTile : TileService() {
    private var refresh: Job? = null

    override fun onCreate() {
        super.onCreate()
        Graph.init(this)
    }

    override fun onStartListening() {
        refresh = CoroutineScope(Dispatchers.Main).launch {
            val next = withContext(Dispatchers.IO) { NextLessonSource.find() }
            qsTile?.let { show(it, next?.lesson) }
        }
    }

    override fun onStopListening() {
        refresh?.cancel()
    }

    private fun show(tile: Tile, lesson: Lesson?) {
        val tr = Tr(Graph.settings.isRussian())
        val now = SpbuTime.now()
        tile.label = lesson?.title ?: tr("Занятий нет", "No classes")
        tile.icon = Icon.createWithResource(this, R.drawable.ic_notification)
        tile.state = if (lesson == null) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = lesson?.let { if (it.isRunning(now)) tr.remaining(it.endDt, now) else tr.countdown(it.startDt, now) }
        }
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    override fun onClick() {
        val open = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE))
        } else {
            startActivityAndCollapse(open)
        }
    }
}
