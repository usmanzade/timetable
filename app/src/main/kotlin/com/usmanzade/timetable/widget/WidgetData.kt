package com.usmanzade.timetable.widget

import android.content.Context
import android.content.Intent
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StrikethroughSpan
import android.view.View
import android.widget.RemoteViews
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.R
import com.usmanzade.timetable.Tr
import com.usmanzade.timetable.data.Lesson
import com.usmanzade.timetable.data.Subject
import com.usmanzade.timetable.data.weekMonday
import com.usmanzade.timetable.locale
import java.time.LocalDate
import java.time.format.DateTimeFormatter

sealed interface WidgetItem {
    data class Header(val text: String) : WidgetItem
    data class Entry(val lesson: Lesson, val color: Int) : WidgetItem
}

data class WidgetWeek(val subject: Subject, val monday: LocalDate)

object WidgetData {
    private const val STALE_MS = 30 * 60_000L
    private val clock = DateTimeFormatter.ofPattern("HH:mm")

    fun staleWeek(context: Context, id: Int): WidgetWeek? {
        val state = WidgetPrefs.get(context, id)
        val subject = WidgetPrefs.resolveSubject(state) ?: return null
        val monday = WidgetPrefs.range(state).start.weekMonday()
        return WidgetWeek(subject, monday).takeIf { isStale(subject, monday) }
    }

    fun isStale(subject: Subject, monday: LocalDate): Boolean = Graph.repo.ageMillis(subject, monday) > STALE_MS

    fun items(context: Context, id: Int): List<WidgetItem> {
        val state = WidgetPrefs.get(context, id)
        val subject = WidgetPrefs.resolveSubject(state) ?: return emptyList()
        val range = WidgetPrefs.range(state)
        val lessons = Graph.repo.cached(subject, range.start.weekMonday()).orEmpty().filter { it.date in range }
        if (!state.week) return lessons.map { entry(context, it) }

        val dayFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM", Tr(Graph.settings.isRussian()).locale())
        return lessons.groupBy { it.date }.flatMap { (date, day) ->
            listOf(WidgetItem.Header(date.format(dayFormat).replaceFirstChar { it.uppercase() })) +
                day.map { entry(context, it) }
        }
    }

    private fun entry(context: Context, lesson: Lesson) = WidgetItem.Entry(
        lesson = lesson,
        color = if (lesson.cancelled) context.getColor(R.color.widget_cancelled) else Graph.settings.colorFor(lesson.category),
    )

    fun view(context: Context, item: WidgetItem): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_item)
        val isHeader = item is WidgetItem.Header
        views.setViewVisibility(R.id.day_header, if (isHeader) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.lesson_row, if (isHeader) View.GONE else View.VISIBLE)
        when (item) {
            is WidgetItem.Header -> views.setTextViewText(R.id.day_header, item.text)
            is WidgetItem.Entry -> bindLesson(views, item)
        }
        views.setOnClickFillInIntent(R.id.item_root, Intent())
        return views
    }

    private fun bindLesson(views: RemoteViews, item: WidgetItem.Entry) {
        val lesson = item.lesson
        val title = SpannableString(lesson.title)
        if (lesson.cancelled) title.setSpan(StrikethroughSpan(), 0, title.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        views.setTextViewText(R.id.item_time, if (lesson.allDay) "—" else lesson.startDt.format(clock))
        views.setTextColor(R.id.item_time, item.color)
        views.setTextViewText(R.id.item_title, title)
        views.setTextViewText(
            R.id.item_sub,
            listOfNotNull(lesson.type, lesson.locations, lesson.educators).filter { it.isNotBlank() }.joinToString(" · "),
        )
    }
}
