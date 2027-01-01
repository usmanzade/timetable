package com.usmanzade.timetable.data

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.io.IOException
import java.time.LocalDate

sealed interface EducatorResolution {
    data class One(val educator: EducatorInfo) : EducatorResolution
    data class Many(val candidates: List<EducatorInfo>) : EducatorResolution
    data object Failed : EducatorResolution
}

object EducatorMatch {
    private const val MAX_VERIFIED_CANDIDATES = 12

    private class Candidates(val people: List<EducatorInfo>, val exact: Boolean)

    private enum class Evidence { NONE, SAME_TIME, SAME_LESSON }

    private data class PersonName(val surname: String, val initials: List<Char>) {
        fun sameSurname(other: PersonName) = surname.normalized() == other.surname.normalized()

        fun matches(other: PersonName) = sameSurname(other) && other.initials.take(initials.size) == initials
    }

    private fun String.normalized() = lowercase().replace('ё', 'е')

    private fun parse(name: String): PersonName? {
        val tokens = name.substringBefore(',').split(' ', '.').filter { it.isNotBlank() }
        if (tokens.isEmpty()) return null
        val abbreviated = tokens.drop(1).takeLastWhile { it.length == 1 }
        val surnameSize = if (abbreviated.isEmpty()) 1 else tokens.size - abbreviated.size
        return PersonName(
            surname = tokens.take(surnameSize).joinToString(" "),
            initials = tokens.drop(surnameSize).map { it.normalized().first() },
        )
    }

    suspend fun resolve(
        name: String,
        lesson: Lesson?,
        search: suspend (String) -> List<EducatorInfo>,
        eventsOf: suspend (EducatorInfo, LocalDate, LocalDate) -> List<Lesson>,
    ): EducatorResolution {
        val person = parse(name) ?: return EducatorResolution.Failed
        val found = findCandidates(person, search)
        val candidates = found.people
        return when {
            candidates.isEmpty() -> EducatorResolution.Failed
            found.exact && candidates.size == 1 -> EducatorResolution.One(candidates.single())
            lesson == null -> EducatorResolution.Many(candidates)
            else -> verify(candidates, lesson, eventsOf)
        }
    }

    private suspend fun findCandidates(
        person: PersonName,
        search: suspend (String) -> List<EducatorInfo>,
    ): Candidates {
        val queries = listOfNotNull(
            person.initials.firstOrNull()?.let { "${person.surname} ${it.uppercaseChar()}" },
            person.surname,
        )
        var namesakes = emptyList<EducatorInfo>()
        for (query in queries) {
            val found = try {
                search(query)
            } catch (_: IOException) {
                continue
            }
            val matched = found.filter { parse(it.shortName)?.let(person::matches) == true }
            if (matched.isNotEmpty()) return Candidates(matched, exact = true)
            namesakes = found.filter { parse(it.shortName)?.let(person::sameSurname) == true }
        }
        return Candidates(namesakes, exact = false)
    }

    private suspend fun verify(
        candidates: List<EducatorInfo>,
        lesson: Lesson,
        eventsOf: suspend (EducatorInfo, LocalDate, LocalDate) -> List<Lesson>,
    ): EducatorResolution {
        val evidence = coroutineScope {
            candidates.take(MAX_VERIFIED_CANDIDATES).map { candidate ->
                async {
                    val events = try {
                        eventsOf(candidate, lesson.date, lesson.date)
                    } catch (_: IOException) {
                        emptyList()
                    }
                    candidate to (events.maxOfOrNull { evidence(lesson, it) } ?: Evidence.NONE)
                }
            }.awaitAll()
        }
        val strongest = evidence.maxOf { it.second }
        if (strongest == Evidence.NONE) return EducatorResolution.Many(candidates)
        val verified = evidence.filter { it.second == strongest }.map { it.first }
        return verified.singleOrNull()?.let(EducatorResolution::One) ?: EducatorResolution.Many(verified)
    }

    private fun evidence(lesson: Lesson, event: Lesson): Evidence = when {
        event.start != lesson.start || event.end != lesson.end -> Evidence.NONE
        event.subject.normalized() == lesson.subject.normalized() -> Evidence.SAME_LESSON
        else -> Evidence.SAME_TIME
    }
}
