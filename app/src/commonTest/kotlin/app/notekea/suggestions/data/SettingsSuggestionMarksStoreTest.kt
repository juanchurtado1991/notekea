package app.notekea.suggestions.data

import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.time.CalendarDate
import app.notekea.suggestions.domain.SuggestionMarks
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Each vault's marks kept apart, read back as written, ids with the separator in them too. */
class SettingsSuggestionMarksStoreTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = SettingsSuggestionMarksStore(
        settings = MapSettings(),
        dispatchers = FakeAppDispatchers(dispatcher)
    )

    @Test
    fun `marks are read back as written, and another vault has none`() = runTest(dispatcher) {
        val marks = SuggestionMarks(
            dismissed = setOf("link|Recipes/Arepas.md|hogao"),
            snoozed = mapOf(
                "date|Home/Contract.md|2026-12-20" to CalendarDate(
                    year = 2026,
                    month = 12,
                    day = 12
                )
            ),
            seen = setOf("copy|A.md|A 1.md")
        )

        store.write(vaultPath = "/vaults/one", marks = marks)

        assertEquals(
            expected = listOf(marks, SuggestionMarks()),
            actual = listOf(
                store.read(vaultPath = "/vaults/one"),
                store.read(vaultPath = "/vaults/two")
            )
        )
    }
}
