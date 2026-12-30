package app.notekea.smokerun

import androidx.compose.ui.test.ExperimentalTestApi
import java.io.File
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class PersonalNotesMemoryRunTest {
    @Test
    fun `memory of Personal Notes comes back after its notes and the vault close`() = smokeRun(
        RUN,
        listOf(VAULT),
        { vaults -> PerformanceVaults.writeLongNote(File(vaults, VAULT)) }
    ) { app ->
        openVault(app, VAULT, WELCOME)

        measureVault(
            app,
            RUN,
            VAULT,
            NOTES,
            SEARCH,
            longNote = PerformanceVaults.LONG_NOTE to PerformanceVaults.LONG_NOTE_END,
            openMillis = OPEN_MILLIS
        )
    }

    companion object {
        private const val OPEN_MILLIS = 10_000L
        private const val RUN = "personal-notes"
        private const val VAULT = "Personal Notes"
        private const val WELCOME = "Welcome"
        private val SEARCH = "tomato" to "Tomato plan"
        private val NOTES = listOf(
            "Arepas",
            "Café con leche",
            "Pasta e fagioli",
            "Lisbon trip",
            "Packing checklist",
            "Tomato plan",
            "Reading list",
            "Welcome",
            "Notekea roadmap thoughts",
            "2026-10-20",
            "2026-10-21",
            "2026-10-22"
        ).map {
            it to it
        }
    }
}
