package com.usmanzade.timetable.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import java.time.format.DateTimeParseException

object ApiParser {
    fun divisions(root: JsonElement): List<Division> = root.objects().mapNotNull { o ->
        Division(
            alias = o.string("Alias") ?: return@mapNotNull null,
            name = o.string("Name") ?: return@mapNotNull null,
        )
    }

    fun levels(root: JsonElement): List<StudyLevel> = root.objects().map { level ->
        StudyLevel(
            name = level.string("StudyLevelName").orEmpty(),
            programs = level["StudyProgramCombinations"].objects().map { program ->
                StudyProgram(
                    name = program.string("Name").orEmpty(),
                    years = program["AdmissionYears"].objects().mapNotNull(::studyYear),
                )
            },
        )
    }

    private fun studyYear(o: JsonObject): StudyYear? = StudyYear(
        programId = o.long("StudyProgramId") ?: return null,
        name = o.string("YearName") ?: o.string("YearNumber").orEmpty(),
        empty = o.boolean("IsEmpty"),
    )

    fun groups(root: JsonElement): List<GroupInfo> = root.member("Groups").objects().mapNotNull { o ->
        GroupInfo(
            id = o.long("StudentGroupId") ?: return@mapNotNull null,
            name = o.string("StudentGroupName") ?: return@mapNotNull null,
            form = o.string("StudentGroupStudyForm").orEmpty(),
        )
    }

    fun educators(root: JsonElement): List<EducatorInfo> = root.member("Educators").objects().mapNotNull { o ->
        val shortName = o.string("DisplayName")?.trim()
        val fullName = o.string("FullName")?.trim()
        EducatorInfo(
            id = o.long("Id") ?: return@mapNotNull null,
            name = fullName ?: shortName ?: return@mapNotNull null,
            shortName = shortName ?: fullName.orEmpty(),
        )
    }

    fun lessons(root: JsonElement): List<Lesson> {
        val days = root.member("Days") as? JsonArray
            ?: root.member("EducatorEventsDays") as? JsonArray
            ?: throw MalformedResponseException()
        return days.objects()
            .flatMap { it["DayStudyEvents"].objects() }
            .mapNotNull(::lesson)
            .filter(::hasValidTime)
            .mergeGroups()
            .sortedBy { it.start }
    }

    private fun lesson(o: JsonObject): Lesson? {
        val start = o.string("Start") ?: return null
        return Lesson(
            subject = o.string("Subject")?.trim().orEmpty(),
            start = start,
            end = o.string("End") ?: start,
            locations = o.string("LocationsDisplayText").orEmpty(),
            educators = o.string("EducatorsDisplayText").orEmpty(),
            educatorNames = o["EducatorIds"].objects().mapNotNull { it.string("Item2")?.trim()?.ifEmpty { null } },
            groups = o.string("ContingentUnitName").orEmpty(),
            cancelled = o.boolean("IsCancelled"),
            timeChanged = o.boolean("TimeWasChanged"),
            locationChanged = o.boolean("LocationsWereChanged"),
            educatorChanged = o.boolean("EducatorsWereReassigned"),
            allDay = o.boolean("AllDay"),
        )
    }

    private fun hasValidTime(lesson: Lesson): Boolean = try {
        lesson.startDt <= lesson.endDt
    } catch (_: DateTimeParseException) {
        false
    }

    private fun List<Lesson>.mergeGroups(): List<Lesson> =
        groupBy { it.copy(groups = "") }.map { (lesson, same) ->
            lesson.copy(groups = same.map { it.groups }.filter { it.isNotBlank() }.distinct().joinToString(", "))
        }

    private fun JsonElement?.objects(): List<JsonObject> = (this as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
    private fun JsonElement.member(key: String): JsonElement? = (this as? JsonObject)?.get(key)
    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.long(key: String): Long? = (this[key] as? JsonPrimitive)?.longOrNull
    private fun JsonObject.boolean(key: String): Boolean = (this[key] as? JsonPrimitive)?.booleanOrNull ?: false
}
