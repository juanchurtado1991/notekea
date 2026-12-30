package app.notekea.core.notes.data

import app.notekea.core.common.FakeClock
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.core.platform.data.JvmLocalCalendar
import app.notekea.feature.templates.domain.CreateTemplatesFolderUseCase
import app.notekea.feature.tree.domain.files.ApplyTemplateUseCase
import java.time.ZoneId
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import okio.FileSystem

class TemplatesOnDiskTest : VaultOnDiskTestBase() {
    private val locks = NoteLocks()
    private val settings = ObsidianVaultSettingsReader(FileSystem.SYSTEM, dispatchers)
    private val operations = OkioNoteFileOperations(
        FileSystem.SYSTEM,
        dispatchers,
        locks
    )
    private val store = OkioNoteContentStore(
        FileSystem.SYSTEM,
        dispatchers,
        NioNoteFileAttributes(),
        locks
    )

    @Test
    fun `templates json is read as Obsidian writes it, blank fields and a missing file falling back`() =
        runTest(testDispatcher) {
            val missing = settings.templates(vaultPath)
            vault.resolve(".obsidian").createDirectories()

            vault.resolve(".obsidian/templates.json").writeText(
                """{"folder":"/Meta/Templates/","dateFormat":"DD.MM.YYYY","timeFormat":"h:mm A"}"""
            )

            val full = settings.templates(vaultPath)
            vault.resolve(".obsidian/templates.json").writeText("""{"folder":""}""")
            val blank = settings.templates(vaultPath)

            assertEquals(
                listOf(
                    null,
                    TemplateSettings(
                        "Meta/Templates",
                        "DD.MM.YYYY",
                        "h:mm A"
                    ),
                    TemplateSettings("", "YYYY-MM-DD", "HH:mm")
                ),
                listOf(missing, full, blank)
            )
        }

    @Test
    fun `the folder is made with its example, and a new note is filled from it in the user's time zone`() =
        runTest(testDispatcher) {
            val example = CreateTemplatesFolderUseCase(
                vaultSettingsReader = settings,
                noteFileOperations = operations,
                noteContentStore = store
            )(vaultPath, "Meeting notes", EXAMPLE)

            vault.resolve("Kickoff.md").writeText("")

            val applied = ApplyTemplateUseCase(fillTemplate = fillTemplate(), noteContentStore = store)(
                vaultPath,
                RelativePath("Kickoff.md"),
                RelativePath("templates/Meeting notes.md")
            )

            assertEquals(
                listOf(
                    Outcome.Success(RelativePath("templates/Meeting notes.md")),
                    Outcome.Success(Unit),
                    "---\ntags: meeting\n---\n# Kickoff\n2026-10-27 05:00\n"
                ),
                listOf(example, applied, vault.resolve("Kickoff.md").readText())
            )
        }

    private fun fillTemplate(): FillTemplateUseCase = FillTemplateUseCase(
        settings,
        store,
        JvmLocalCalendar({ ZoneId.of("Asia/Tokyo") }),
        FakeClock(Instant.parse("2026-10-26T20:00:00Z"))
    )

    companion object {
        private const val EXAMPLE = "---\r\ntags: meeting\r\n---\r\n# {{title}}\r\n{{date}} {{time}}\r\n"
    }
}
