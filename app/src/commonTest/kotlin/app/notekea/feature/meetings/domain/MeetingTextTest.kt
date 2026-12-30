package app.notekea.feature.meetings.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class MeetingTextTest {
    @Test
    fun `the time has hours only when there are`() {
        assertEquals(
            listOf("00:00", "12:43", "59:59", "1:00:00", "2:05:09"),
            listOf(0, 763, 3_599, 3_600, 7_509).map(MeetingText::timeOf)
        )
    }
}
