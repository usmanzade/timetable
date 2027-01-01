package com.usmanzade.timetable.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri

object Links {
    const val AUTHOR_GITHUB = "https://github.com/usmanzade"
    const val APP_REPO = "github.com/usmanzade/timetable"
    const val RELEASES = "https://github.com/usmanzade/timetable/releases"
}

fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        return
    }
}

private val ONLINE = listOf(
    "онлайн", "online", "дистанц", "zoom", "teams", "webinar", "вебинар", "ссылк",
    "информационно-коммуникац", "коммуникационных технологий", "электронн",
)
private val ICT = Regex("(?<![а-яa-z])икт(?![а-яa-z])", RegexOption.IGNORE_CASE)

fun isMappable(location: String): Boolean {
    val l = location.lowercase()
    return location.isNotBlank() && ONLINE.none { l.contains(it) } && !ICT.containsMatchIn(location)
}

private val AUDITORIUM = Regex(",?\\s*ауд(итория)?\\.?.*$", RegexOption.IGNORE_CASE)
private val ROOM_AFTER_BUILDING = Regex("(\\sд\\..*?),\\s*\\d+[а-яa-z]?$", RegexOption.IGNORE_CASE)

fun mapQuery(location: String): String {
    val address = location.replace(AUDITORIUM, "").replace(ROOM_AFTER_BUILDING, "$1").trim()
    return if (address.contains("петербург", ignoreCase = true)) address else "Санкт-Петербург, $address"
}

fun openMap(context: Context, location: String) {
    val query = Uri.encode(mapQuery(location))
    val geo = Intent(Intent.ACTION_VIEW, "geo:0,0?q=$query".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(geo)
    } catch (_: ActivityNotFoundException) {
        openUrl(context, "https://www.google.com/maps/search/?api=1&query=$query")
    }
}
