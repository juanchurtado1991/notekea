package app.notekea.tree.data

import app.notekea.core.data.JvmLocalCalendar
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.data.NioNoteFileAttributes
import app.notekea.core.notes.data.ObsidianVaultSettingsReader
import app.notekea.core.notes.data.OkioNoteContentStore
import app.notekea.core.notes.data.OkioNoteFileOperations
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.tree.domain.FollowedLink
import app.notekea.tree.domain.OpenDailyNoteUseCase
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import java.nio.file.Files
import java.time.ZoneId
import kotlin.io.path.ExperimentalPathApi
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteRecursively
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * Daily notes on real files: Obsidian's `daily-notes.json` read from a temporary vault, and today's
 * note created there by the real adapters, in a real time zone.
 */
@OptIn(ExperimentalPathApi::class)
class DailyNotesOnDiskTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val vault = Files.createTempDirectory(TEMP_PREFIX)
    private val vaultPath = vault.toString()
    private val settings = ObsidianVaultSettingsReader(
        FileSystem.SYSTEM,
        dispatchers
    )

    @AfterTest
    fun deleteVault() {
        vault.deleteRecursively()
    }

    @Test
    fun `daily-notes json is read as Obsidian writes it, blank fields and a missing file falling back`() =
        runTest(testDispatcher) {
            val missing = settings.dailyNotes(vaultPath)
            vault.resolve(".obsidian").createDirectories()

            vault.resolve(".obsidian/daily-notes.json").writeText(
                """{"folder":"/Diary/","format":"DD-MM-YYYY","template":"Templates/Day.md","autorun":false}"""
            )

            val full = settings.dailyNotes(vaultPath)

            vault
                .resolve(
                    ".obsidian/daily-notes.json"
                ).writeText("""{"folder":"","format":""}""")

            val blank = settings.dailyNotes(vaultPath)
            vault.resolve(".obsidian/daily-notes.json").writeText("{not json")

            assertEquals(
                listOf(
                    null,
                    DailyNoteSettings(
                        "Diary",
                        "DD-MM-YYYY",
                        "Templates/Day"
                    ),
                    DailyNoteSettings("", "YYYY-MM-DD", null),
                    null
                ),
                listOf(missing, full, blank, settings.dailyNotes(vaultPath))
            )
        }

    @Test
    fun `a vault without its settings, or with them unreadable, gets Notekea's defaults`() = runTest(testDispatcher) {
        val missing = settings.dailyNotesOrDefault(vaultPath = vaultPath) to
            settings.templatesOrDefault(vaultPath)

        vault.resolve(".obsidian").createDirectories()
        vault.resolve(".obsidian/daily-notes.json").writeText("{not json")
        vault.resolve(".obsidian/templates.json").writeText("""{"folder":"Molds"}""")

        assertEquals(
            listOf(
                DailyNoteSettings.DEFAULT to TemplateSettings.DEFAULT,
                DailyNoteSettings.DEFAULT to TemplateSettings.DEFAULT.copy("Molds")
            ),
            listOf(
                missing,
                settings.dailyNotesOrDefault(vaultPath = vaultPath) to
                    settings.templatesOrDefault(vaultPath)
            )
        )
    }

    @Test
    fun `today's note is created from the template in the user's time zone, in folders made for it`() =
        runTest(testDispatcher) {
            vault.resolve(".obsidian").createDirectories()

            vault.resolve(".obsidian/daily-notes.json").writeText(
                """{"folder":"Journal","format":"YYYY/YYYY-MM-DD","template":"Templates/Day"}"""
            )

            vault.resolve("Templates").createDirectories()
            vault.resolve("Templates/Day.md").writeText("# {{date:dddd, MMMM Do}}\n")
            val tokyo = openDailyNote("Asia/Tokyo")

            val opened = tokyo(vaultPath, null)

            assertEquals(
                Outcome.Success(
                    value = FollowedLink(
                        RelativePath("Journal/2026/2026-10-27.md"),
                        true
                    )
                ) to "# Tuesday, October 27th\n",
                opened to vault.resolve("Journal/2026/2026-10-27.md").readText()
            )
        }

    private fun openDailyNote(zone: String): OpenDailyNoteUseCase = OpenDailyNoteUseCase(
        settings,
        OkioNoteFileOperations(
            FileSystem.SYSTEM,
            dispatchers
        ),
        OkioNoteContentStore(
            FileSystem.SYSTEM,
            dispatchers,
            NioNoteFileAttributes()
        ),
        JvmLocalCalendar({ ZoneId.of(zone) }),
        FakeClock(Instant.parse("2026-10-26T20:00:00Z"))
    )

    companion object {
        private const val TEMP_PREFIX = "notekea-daily"
    }
}
