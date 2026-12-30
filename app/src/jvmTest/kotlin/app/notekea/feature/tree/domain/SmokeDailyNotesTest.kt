package app.notekea.feature.tree.domain

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalMoment
import app.notekea.core.notes.data.ObsidianVaultSettingsReader
import app.notekea.core.notes.domain.links.relativeTo
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.core.notes.domain.templates.TemplateFiller
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem

class SmokeDailyNotesTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dailyNotes = DailyNotes()

    @Test
    fun `1_10-03 the journal's notes are daily notes under the defaults, each next to its neighbors`() {
        val notes = notesOf(PERSONAL_NOTES)

        assertEquals(
            listOf(null, "Journal/2026-10-20.md", "Journal/2026-10-21.md") to
                listOf("Journal/2026-10-21.md", "Journal/2026-10-22.md", null),
            JOURNAL
                .map {
                    dailyNotes.neighborsOf(
                        it,
                        notes,
                        DailyNoteSettings.DEFAULT
                    )
                }.let { found ->
                    found.map { it?.previous?.value } to found.map { it?.next?.value }
                }
        )
    }

    @Test
    fun `1_10-04 the Daily Vault's settings name its notes, Ideas is not one, and the template fills in`() =
        runTest(testDispatcher) {
            val reader = ObsidianVaultSettingsReader(FileSystem.SYSTEM, FakeAppDispatchers(testDispatcher))

            val settings = reader.dailyNotes(vaultPath = DAILY_VAULT)!!
            val notes = notesOf(DAILY_VAULT)

            val today = CalendarDate(2026, 10, 27)

            val template = File(DAILY_VAULT, settings.template + RelativePath.MARKDOWN_EXTENSION).readText()

            assertEquals(
                listOf(
                    "Diary/2026/October/Tuesday, October 27th 2026.md",
                    "Diary/2026/October/Thursday, October 22nd 2026.md",
                    null,
                    "# Tuesday, October 27th 2026\n\nCreated at 09:15.\n\n## Plan for Tuesday\n\n- [ ] \n"
                ),
                listOf(
                    dailyNotes.pathOf(today, settings).value,
                    dailyNotes
                        .neighborsOf(
                            dailyNotes.pathOf(today, settings),
                            notes + dailyNotes.pathOf(today, settings),
                            settings
                        )?.previous
                        ?.value,
                    dailyNotes.dateOf(RelativePath("Diary/Ideas.md"), settings),
                    TemplateFiller().fill(
                        template,
                        LocalMoment(today, 9, 15),
                        "Tuesday, October 27th 2026",
                        settings.format
                    )
                )
            )
        }

    private fun notesOf(folder: String): List<RelativePath> = File(folder)
        .walkTopDown()
        .filter {
            it.isFile && it.name.endsWith(RelativePath.MARKDOWN_EXTENSION)
        }.map { it.relativeTo(File(folder)).invariantSeparatorsPath }
        .filterNot { path ->
            path.split("/").any { it.startsWith(".") }
        }.map { RelativePath(it) }
        .toList()

    companion object {
        private const val DAILY_VAULT = "../smoke-data/daily"
        private const val PERSONAL_NOTES = "../smoke-data/vaults/Personal Notes"
        private val JOURNAL = listOf(
            "Journal/2026-10-20.md",
            "Journal/2026-10-21.md",
            "Journal/2026-10-22.md"
        ).map { RelativePath(it) }
    }
}
