package com.usmanzade.timetable.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LinksTest {
    @Test
    fun roomIsNotPartOfTheAddress() {
        assertEquals("Санкт-Петербург, 14-я линия В.О., д. 29, лит. A", mapQuery("14-я линия В.О., д. 29, лит. A, 310"))
        assertEquals("Санкт-Петербург, Университетский пр., д. 28", mapQuery("Университетский пр., д. 28, ауд. 2414"))
    }

    @Test
    fun houseNumberSurvives() {
        assertEquals("Санкт-Петербург, Университетская наб., д. 7/9", mapQuery("Университетская наб., д. 7/9"))
        assertEquals("Санкт-Петербург, Университетская наб., 11", mapQuery("Санкт-Петербург, Университетская наб., 11"))
    }

    @Test
    fun onlineLessonHasNoMap() {
        assertFalse(isMappable("С использованием информационно-коммуникационных технологий"))
        assertTrue(isMappable("14-я линия В.О., д. 29"))
    }
}
