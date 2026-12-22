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
        settings,
        FakeAppDispatchers(dispatcher)
    )

    // The code review of 2026-12-20 (X10): no mark left wrote an empty text, kept for good.
    @Test
    fun `no mark left leaves nothing kept`() = runTest(dispatcher) {
        store.write("/notes", SuggestionMarks(setOf("link|A.md|b")))
        store.write("/notes", SuggestionMarks())

        assertEquals(emptySet(), settings.keys)

        assertEquals(
            SuggestionMarks(),
            store.read("/notes")
        )
    }

    @Test
    fun `marks are read back as written, and another vault has none`() = runTest(dispatcher) {
        val marks = SuggestionMarks(
            setOf("link|Recipes/Arepas.md|hogao"),
            mapOf(
                "date|Home/Contract.md|2026-12-20" to CalendarDate(
                    2026,
                    12,
                    12
                )
            )
        )

        store.write("/vaults/one", marks)

        assertEquals(
            listOf(marks, SuggestionMarks()),
            listOf(
                store.read("/vaults/one"),
                store.read("/vaults/two")
            )
        )
    }
}
