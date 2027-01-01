package com.usmanzade.timetable.data

const val MONDAY = "2026-11-30"

fun lesson(
    subject: String = "Алгебра. Часть 1, лекция",
    date: String = MONDAY,
    start: String = "11:15",
    end: String = "12:45",
    locations: String = "14-я линия В.О., д. 29, лит. A, 310",
    educators: String = "Всемирнов М. А., преподаватель",
    cancelled: Boolean = false,
) = Lesson(
    subject = subject,
    start = "${date}T$start:00",
    end = "${date}T$end:00",
    locations = locations,
    educators = educators,
    cancelled = cancelled,
)
