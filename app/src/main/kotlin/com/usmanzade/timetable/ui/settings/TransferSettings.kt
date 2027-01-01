package com.usmanzade.timetable.ui.settings

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.usmanzade.timetable.Graph
import com.usmanzade.timetable.data.Backup
import com.usmanzade.timetable.ui.LocalTr
import com.usmanzade.timetable.work.Scheduler
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.preference.ArrowPreference

private const val BACKUP_TYPE = "application/json"
private const val BACKUP_FILE = "timetable-settings.json"
private const val MAX_BACKUP_BYTES = 1_000_000

@Composable
fun TransferSettings() {
    val tr = LocalTr.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun report(done: Boolean, success: String, failure: String) =
        Toast.makeText(context, if (done) success else failure, Toast.LENGTH_LONG).show()

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_TYPE)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            report(
                done = writeBackup(context, uri),
                success = tr("Настройки сохранены", "Settings saved"),
                failure = tr("Не удалось записать файл", "Couldn't write the file"),
            )
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val backup = readBackup(context, uri)
            backup?.let {
                Graph.settings.restore(it)
                Scheduler.apply(context)
            }
            report(
                done = backup != null,
                success = tr("Настройки перенесены", "Settings restored"),
                failure = tr("Это не файл настроек приложения", "This isn't the app's settings file"),
            )
        }
    }

    ArrowPreference(
        title = tr("Сохранить в файл", "Save to file"),
        summary = tr("Избранное, настройки и заметки", "Favorites, settings and notes"),
        onClick = { export.launch(BACKUP_FILE) },
    )
    ArrowPreference(
        title = tr("Загрузить из файла", "Load from file"),
        summary = tr("Избранное и заметки дополнятся, настройки заменятся", "Favorites and notes are merged, settings are replaced"),
        onClick = { import.launch(arrayOf("*/*")) },
    )
}

private suspend fun writeBackup(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
    try {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(Graph.settings.backup().encode().toByteArray()) } != null
    } catch (_: IOException) {
        false
    }
}

private suspend fun readBackup(context: Context, uri: Uri): Backup? = withContext(Dispatchers.IO) {
    try {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readAtMost(MAX_BACKUP_BYTES) }
        bytes?.let { Backup.decode(it.decodeToString()) }
    } catch (_: IOException) {
        null
    }
}

private fun InputStream.readAtMost(limit: Int): ByteArray? {
    val buffer = ByteArray(limit + 1)
    var size = 0
    while (size < buffer.size) {
        val read = read(buffer, size, buffer.size - size)
        if (read < 0) return buffer.copyOf(size)
        size += read
    }
    return null
}
