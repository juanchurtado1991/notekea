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
    private val settings = MapSettings()
    private val store = SettingsSuggestionMarksStore(
        settings = settings,
        dispatchers = FakeAppDispatchers(dispatcher)
    )

    // The code review of 2026-12-20 (X10): no mark left wrote an empty text, kept for good.
    @Test
    fun `no mark left leaves nothing kept`() = runTest(dispatcher) {
        store.write(vaultPath = "/notes", marks = SuggestionMarks(dismissed = setOf("link|A.md|b")))
        store.write(vaultPath = "/notes", marks = SuggestionMarks())

        assertEquals(expected = emptySet(), actual = settings.keys)

        assertEquals(
            expected = SuggestionMarks(),
            actual = store.read(vaultPath = "/notes")
        )
    }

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
            )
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
