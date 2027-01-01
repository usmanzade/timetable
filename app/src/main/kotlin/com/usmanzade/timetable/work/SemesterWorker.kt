package com.usmanzade.timetable.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.usmanzade.timetable.Graph
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class DownloadState { IDLE, WAITING, RUNNING, DONE, FAILED }

data class SemesterDownload(val state: DownloadState, val percent: Int = 0)

class SemesterWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        Graph.init(applicationContext)
        val favorites = Graph.settings.favorites.value
        favorites.forEachIndexed { index, subject ->
            try {
                Graph.repo.downloadSemester(subject) { part ->
                    setProgress(workDataOf(PERCENT to ((index + part) / favorites.size * FULL).toInt()))
                }
            } catch (_: IOException) {
                return if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
            }
        }
        return Result.success()
    }

    companion object {
        const val NAME = "semester-download"
        private const val PERCENT = "percent"
        private const val FULL = 100
        private const val MAX_RETRIES = 2

        fun progress(context: Context): Flow<SemesterDownload> =
            WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(NAME).map { infos ->
                val info = infos.firstOrNull() ?: return@map SemesterDownload(DownloadState.IDLE)
                SemesterDownload(stateOf(info.state), info.progress.getInt(PERCENT, 0))
            }

        private fun stateOf(state: WorkInfo.State): DownloadState = when (state) {
            WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> DownloadState.WAITING
            WorkInfo.State.RUNNING -> DownloadState.RUNNING
            WorkInfo.State.SUCCEEDED -> DownloadState.DONE
            WorkInfo.State.FAILED -> DownloadState.FAILED
            WorkInfo.State.CANCELLED -> DownloadState.IDLE
        }
    }
}
