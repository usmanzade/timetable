package com.usmanzade.timetable.data

import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RepositoryTest {
    private val dir: File = Files.createTempDirectory("timetable").toFile()
    private val group = Subject(Subject.Kind.GROUP, "1", "26.Б01")
    private val neighbour = Subject(Subject.Kind.GROUP, "11", "26.Б11")
    private val monday = LocalDate.parse(MONDAY)

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    @Test
    fun baselineSurvivesRestart() {
        Repository(dir).saveBaseline(group, monday, listOf(lesson()))
        assertEquals(listOf(lesson()), Repository(dir).baseline(group, monday))
    }

    @Test
    fun forgettingOneGroupKeepsItsNeighbour() {
        val repository = Repository(dir)
        listOf(group, neighbour).forEach { repository.saveBaseline(it, monday, listOf(lesson())) }
        repository.forget(group)
        assertNull(repository.baseline(group, monday))
        assertEquals(listOf(lesson()), repository.baseline(neighbour, monday))
    }

    @Test
    fun pruneRemovesOldWeeksAndLegacySnapshots() {
        val thisMonday = SpbuTime.today().weekMonday()
        val cache = File(dir, "week-cache").apply { mkdirs() }
        val kept = File(cache, "group_1_$thisMonday.json").apply { writeText("[]") }
        File(cache, "group_1_2020-01-06.json").writeText("[]")
        File(cache, "snap_group_1_$thisMonday.json").writeText("[]")
        Repository(dir).prune()
        assertEquals(listOf(kept), cache.listFiles()?.toList())
    }

    @Test
    fun brokenCacheFileIsIgnored() {
        File(dir, "week-cache").mkdirs()
        File(dir, "week-cache/group_1_$monday.json").writeText("[{")
        assertNull(Repository(dir).cached(group, monday))
        assertTrue(Repository(dir).ageMillis(group, monday) < Long.MAX_VALUE)
    }

    @Test
    fun clearedCacheTakesNoSpaceAndKeepsBaselines() {
        val repository = Repository(dir)
        File(dir, "week-cache").mkdirs()
        File(dir, "week-cache/group_1_$monday.json").writeText("[]")
        repository.saveBaseline(group, monday, listOf(lesson()))
        assertTrue(repository.cacheSize() > 0)
        repository.clearCache()
        assertEquals(0, repository.cacheSize())
        assertEquals(listOf(lesson()), repository.baseline(group, monday))
    }
}
