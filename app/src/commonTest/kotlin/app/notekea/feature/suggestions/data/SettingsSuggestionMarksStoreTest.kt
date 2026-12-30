package app.notekea.feature.suggestions.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.time.CalendarDate
import app.notekea.feature.suggestions.domain.SuggestionMarks
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class SettingsSuggestionMarksStoreTest {
    private val dispatcher = StandardTestDispatcher()
    private val settings = MapSettings()
    private val store = SettingsSuggestionMarksStore(settings, FakeAppDispatchers(dispatcher))

    @Test
    fun `no mark left leaves nothing kept`() = runTest(dispatcher) {
        store.write("/notes", SuggestionMarks(setOf("link|A.md|b")))
        store.write("/notes", SuggestionMarks())

        assertEquals(emptySet(), settings.keys)

        assertEquals(SuggestionMarks(), store.read("/notes"))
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

        assertEquals(listOf(marks, SuggestionMarks()), listOf(store.read("/vaults/one"), store.read("/vaults/two")))
    }
}
