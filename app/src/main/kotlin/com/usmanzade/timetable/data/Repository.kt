package com.usmanzade.timetable.data

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class Repository(filesDir: File) {
    private val cache = WeekStore(File(filesDir, "week-cache"))
    private val baselines = WeekStore(File(filesDir, "week-baseline"))

    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision

    fun cached(subject: Subject, monday: LocalDate): List<Lesson>? = cache.read(subject, monday)

    fun ageMillis(subject: Subject, monday: LocalDate): Long = cache.ageMillis(subject, monday)

    suspend fun fetchWeeks(subject: Subject, mondays: Collection<LocalDate>): Map<LocalDate, List<Lesson>> {
        val byWeek = SpbuApi.events(subject, mondays.min(), mondays.max().plusDays(LAST_DAY_OFFSET))
            .groupBy { it.date.weekMonday() }
        return withContext(Dispatchers.IO) {
            mondays.associateWith { monday ->
                byWeek[monday].orEmpty().also { lessons ->
                    cache.write(subject, monday, lessons)
                    if (!baselines.contains(subject, monday)) baselines.write(subject, monday, lessons)
                }
            }
        }.also { _revision.update { it + 1 } }
    }

    suspend fun downloadSemester(subject: Subject, onProgress: suspend (Float) -> Unit = {}) =
        download(subject, remainingWeeks(), onProgress)

    suspend fun downloadMissingWeeks(subject: Subject) =
        download(subject, withContext(Dispatchers.IO) { remainingWeeks().filterNot { cache.contains(subject, it) } })

    private suspend fun download(subject: Subject, mondays: List<LocalDate>, onProgress: suspend (Float) -> Unit = {}) {
        val parts = mondays.chunked(WEEKS_PER_REQUEST)
        parts.forEachIndexed { index, part ->
            fetchWeeks(subject, part)
            onProgress((index + 1f) / parts.size)
        }
    }

    suspend fun remainingLessons(subject: Subject): List<Lesson> = withContext(Dispatchers.IO) {
        val today = SpbuTime.today()
        remainingWeeks().flatMap { cache.read(subject, it).orEmpty() }.filter { it.date >= today }
    }

    private fun remainingWeeks(): List<LocalDate> = SpbuTime.today().let { Semester.of(it).mondaysFrom(it) }

    fun cacheSize(): Long = cache.size()

    fun clearCache() = cache.clear()

    fun baseline(subject: Subject, monday: LocalDate): List<Lesson>? = baselines.read(subject, monday)

    fun saveBaseline(subject: Subject, monday: LocalDate, lessons: List<Lesson>) =
        baselines.write(subject, monday, lessons)

    fun resetBaselines() = baselines.clear()

    fun forget(subject: Subject) {
        cache.forget(subject)
        baselines.forget(subject)
    }

    fun prune() {
        val currentWeek = SpbuTime.today().weekMonday()
        cache.removeBefore(currentWeek.minusWeeks(KEPT_PAST_WEEKS))
        baselines.removeBefore(currentWeek)
    }

    private companion object {
        const val LAST_DAY_OFFSET = 6L
        const val KEPT_PAST_WEEKS = 26L
        const val WEEKS_PER_REQUEST = 6
    }
}

private class WeekStore(private val dir: File) {
    private val memory = ConcurrentHashMap<String, List<Lesson>>()

    private fun key(subject: Subject, monday: LocalDate) = "${subject.key}_$monday"
    private fun file(subject: Subject, monday: LocalDate) = File(dir, key(subject, monday) + EXTENSION)

    fun contains(subject: Subject, monday: LocalDate): Boolean = file(subject, monday).exists()

    fun read(subject: Subject, monday: LocalDate): List<Lesson>? {
        val key = key(subject, monday)
        memory[key]?.let { return it }
        return try {
            json.decodeFromString(serializer, file(subject, monday).readText())
                .also { memory[key] = it }
        } catch (_: IOException) {
            null
        } catch (_: SerializationException) {
            null
        }
    }

    fun write(subject: Subject, monday: LocalDate, lessons: List<Lesson>) {
        memory[key(subject, monday)] = lessons
        try {
            dir.mkdirs()
            val draft = File.createTempFile(DRAFT_PREFIX, null, dir)
            draft.writeText(json.encodeToString(serializer, lessons))
            Files.move(draft.toPath(), file(subject, monday).toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (_: IOException) {
            return
        }
    }

    fun ageMillis(subject: Subject, monday: LocalDate): Long {
        val modified = file(subject, monday).lastModified()
        return if (modified == 0L) Long.MAX_VALUE else System.currentTimeMillis() - modified
    }

    fun forget(subject: Subject) = removeIf { it.startsWith("${subject.key}_") }

    fun clear() = removeIf { true }

    fun size(): Long = dir.listFiles().orEmpty().sumOf { it.length() }

    fun removeBefore(monday: LocalDate) {
        val oldest = monday.toString()
        removeIf { it.startsWith(LEGACY_PREFIX) || it.startsWith(DRAFT_PREFIX) || it.substringAfterLast('_') < oldest }
    }

    private fun removeIf(obsolete: (String) -> Boolean) {
        memory.keys.removeAll(obsolete)
        dir.listFiles()?.filter { obsolete(it.name.removeSuffix(EXTENSION)) }?.forEach { it.delete() }
    }

    private companion object {
        const val EXTENSION = ".json"
        const val LEGACY_PREFIX = "snap_"
        const val DRAFT_PREFIX = "draft"
        val json = Json { ignoreUnknownKeys = true }
        val serializer = ListSerializer(Lesson.serializer())
    }
}
