package com.usmanzade.timetable.data

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ApiParserTest {
    private fun event(group: String) = """
        {"Start":"2026-12-21T11:30:00","End":"2026-12-21T13:00:00",
        "Subject":"Геометрия и топология, контрольная работа",
        "LocationsDisplayText":"14-я линия В.О., д. 29, лит. A, 310",
        "EducatorsDisplayText":"Фоминых Е. А., доцент","ContingentUnitsDisplayTest":null,
        "ContingentUnitName":"$group","IsCancelled":false,"TimeWasChanged":true,
        "LocationsWereChanged":false,"EducatorsWereReassigned":false,"AllDay":false,
        "EducatorIds":[{"Item1":-1,"Item2":"Фоминых Е. А., доцент"}]}
    """

    private fun parse(text: String) = ApiParser.lessons(Json.parseToJsonElement(text))

    @Test
    fun groupScheduleIsParsed() {
        val lesson = parse("""{"Days":[{"Day":"2026-12-21T00:00:00","DayStudyEvents":[${event("")}]}]}""").single()
        assertEquals("Геометрия и топология", lesson.title)
        assertEquals("контрольная работа", lesson.type)
        assertEquals(listOf("Фоминых Е. А., доцент"), lesson.educatorNames)
        assertTrue(lesson.timeChanged)
    }

    @Test
    fun educatorLessonRepeatedForEveryGroupBecomesOne() {
        val events = "${event("26.Б08-мкн")},${event("26.Б07-мкн")}"
        val lesson = parse("""{"EducatorEventsDays":[{"DayStudyEvents":[$events]}]}""").single()
        assertEquals("26.Б08-мкн, 26.Б07-мкн", lesson.groups)
    }

    @Test
    fun emptyWeekIsNotAnError() = assertEquals(emptyList(), parse("""{"Days":[]}"""))

    @Test
    fun lessonWithoutDateIsSkipped() {
        assertEquals(emptyList(), parse("""{"Days":[{"DayStudyEvents":[{"Start":"11:00:00","End":"12:30:00"}]}]}"""))
    }

    @Test
    fun unknownResponseIsNotAnEmptyWeek() {
        assertFailsWith<MalformedResponseException> { parse("""{"errors":["Educator id=-1 was not found"]}""") }
    }

    @Test
    fun educatorKeepsFullAndShortNames() {
        val root = Json.parseToJsonElement(
            """{"Educators":[{"Id":18983,"DisplayName":"Фоминых Е. А.","FullName":"Фоминых Евгений Анатольевич "}]}""",
        )
        assertEquals(
            EducatorInfo(18983, "Фоминых Евгений Анатольевич", "Фоминых Е. А."),
            ApiParser.educators(root).single(),
        )
    }

    @Test
    fun groupsAreParsed() {
        val root = Json.parseToJsonElement(
            """{"Id":18950,"Groups":[{"StudentGroupId":474464,"StudentGroupName":"26.Б07-мкн","StudentGroupStudyForm":"очная"}]}""",
        )
        assertEquals(GroupInfo(474464, "26.Б07-мкн", "очная"), ApiParser.groups(root).single())
    }
}
