package app.notekea.core.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class SetToggleTest {
    @Test
    fun `an item is taken out of a set that holds it and put in one that does not`() {
        val tags = setOf("home", "work")

        assertEquals(
            listOf(setOf("home"), setOf("home", "work", "trips")),
            listOf(tags.toggled("work"), tags.toggled("trips"))
        )
    }
}
