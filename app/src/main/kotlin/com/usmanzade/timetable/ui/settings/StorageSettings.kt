package com.usmanzade.timetable.ui.settings

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.Tr
import com.usmanzade.timetable.ui.LocalTr
import com.usmanzade.timetable.work.DownloadState
import com.usmanzade.timetable.work.Scheduler
import com.usmanzade.timetable.work.SemesterDownload
import com.usmanzade.timetable.work.SemesterWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun StorageSettings() {
    val tr = LocalTr.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val favorites by Graph.settings.favorites.collectAsState()
    val download by remember(context) { SemesterWorker.progress(context) }
        .collectAsState(SemesterDownload(DownloadState.IDLE))
    var cacheSize by remember { mutableLongStateOf(0L) }
    var confirming by remember { mutableStateOf(false) }

    LaunchedEffect(download) {
        cacheSize = withContext(Dispatchers.IO) { Graph.repo.cacheSize() }
    }

    ArrowPreference(
        title = tr("Скачать семестр", "Download semester"),
        summary = downloadSummary(download, tr),
        enabled = favorites.isNotEmpty() && download.state != DownloadState.RUNNING,
        onClick = { Scheduler.downloadSemester(context) },
    )
    ArrowPreference(
        title = tr("Сохранённое расписание", "Saved timetable"),
        summary = Formatter.formatShortFileSize(context, cacheSize),
        enabled = cacheSize > 0,
        onClick = { confirming = true },
    )
    ClearCacheDialog(
        show = confirming,
        onDismiss = { confirming = false },
        onConfirm = {
            confirming = false
            scope.launch {
                cacheSize = withContext(Dispatchers.IO) {
                    Graph.repo.clearCache()
                    Graph.repo.cacheSize()
                }
            }
        },
    )
}

private fun downloadSummary(download: SemesterDownload, tr: Tr): String = when (download.state) {
    DownloadState.IDLE -> tr("Всё избранное будет доступно без сети", "All favorites will work offline")
    DownloadState.WAITING -> tr("Ждём сеть", "Waiting for network")
    DownloadState.RUNNING -> tr("Загружено ${download.percent}%", "${download.percent}% downloaded")
    DownloadState.DONE -> tr("Готово, можно спускаться в метро", "Done, ready for the subway")
    DownloadState.FAILED -> tr("Не удалось загрузить, попробуйте ещё раз", "Download failed, try again")
}

@Composable
private fun ClearCacheDialog(show: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val tr = LocalTr.current
    OverlayDialog(
        show = show,
        title = tr("Удалить сохранённое расписание?", "Delete the saved timetable?"),
        summary = tr(
            "Избранное и настройки останутся, а занятия загрузятся снова при появлении сети.",
            "Favorites and settings stay. Classes will be loaded again once you're online.",
        ),
        onDismissRequest = onDismiss,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text(tr("Отмена", "Cancel"), color = MiuixTheme.colorScheme.onSurface)
            }
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColorsPrimary(), modifier = Modifier.weight(1f)) {
                Text(tr("Удалить", "Delete"), color = MiuixTheme.colorScheme.onPrimary)
            }
        }
    }
}
