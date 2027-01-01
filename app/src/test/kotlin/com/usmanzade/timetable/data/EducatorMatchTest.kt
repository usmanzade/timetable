package com.usmanzade.timetable.data

import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

class EducatorMatchTest {
    private val evgeny = EducatorInfo(18983, "Фоминых Евгений Анатольевич", "Фоминых Е. А.")
    private val alexander = EducatorInfo(11878, "Фоминых Александр Владимирович", "Фоминых А. В.")
    private val andrey = EducatorInfo(11942, "Иванов Андрей Александрович", "Иванов А. А.")
    private val alexey = EducatorInfo(76542, "Иванов Алексей Анатольевич", "Иванов А. А.")

    private fun resolve(
        name: String,
        people: List<EducatorInfo>,
        lesson: Lesson? = null,
        events: Map<EducatorInfo, List<Lesson>> = emptyMap(),
    ) = runBlocking {
        EducatorMatch.resolve(
            name = name,
            lesson = lesson,
            search = { query -> people.filter { it.shortName.startsWith(query, ignoreCase = true) } },
            eventsOf = { educator, _, _ -> events[educator].orEmpty() },
        )
    }

    @Test
    fun positionIsNotAnInitial() {
        assertEquals(EducatorResolution.One(evgeny), resolve("Фоминых Е. А., доцент", listOf(alexander, evgeny)))
    }

    @Test
    fun namesakesAreResolvedByLesson() {
        val lesson = lesson()
        assertEquals(
            EducatorResolution.One(alexey),
            resolve("Иванов А. А., профессор", listOf(andrey, alexey), lesson, mapOf(alexey to listOf(lesson))),
        )
    }

    @Test
    fun unverifiedNamesakesAreOffered() {
        assertEquals(
            EducatorResolution.Many(listOf(andrey, alexey)),
            resolve("Иванов А. А.", listOf(andrey, alexey), lesson()),
        )
    }

    @Test
    fun doubleSurnameWithSingleInitial() {
        val person = EducatorInfo(1, "Гонсалес Седилло Хоел Иван", "Гонсалес Седилло Х.")
        assertEquals(EducatorResolution.One(person), resolve("Гонсалес Седилло Х., ассистент", listOf(person)))
    }

    @Test
    fun hyphenatedSurname() {
        val person = EducatorInfo(2, "Чивчи-Баши Анна Геннадьевна", "Чивчи-Баши А. Г.")
        assertEquals(EducatorResolution.One(person), resolve("Чивчи-Баши А. Г., старший преподаватель", listOf(person)))
    }

    @Test
    fun yoAndYeAreTheSameLetter() = runBlocking {
        val person = EducatorInfo(3, "Королев Алексей Васильевич", "Королев А. В.")
        val resolution = EducatorMatch.resolve("Королёв А. В.", null, { listOf(person) }, { _, _, _ -> emptyList() })
        assertEquals(EducatorResolution.One(person), resolution)
    }

    @Test
    fun strangerWithTheSameSurnameIsNotOpenedSilently() {
        assertEquals(EducatorResolution.Many(listOf(alexander)), resolve("Фоминых И. И.", listOf(alexander)))
    }

    @Test
    fun brokenNetworkIsAFailure() = runBlocking {
        val resolution = EducatorMatch.resolve("Иванов А. А.", null, { throw IOException() }, { _, _, _ -> emptyList() })
        assertEquals(EducatorResolution.Failed, resolution)
    }
}
