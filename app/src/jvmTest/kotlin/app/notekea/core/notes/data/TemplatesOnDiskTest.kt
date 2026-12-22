package app.notekea.core.notes.data

import app.notekea.core.data.JvmLocalCalendar
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.templates.domain.CreateTemplatesFolderUseCase
import app.notekea.tree.domain.ApplyTemplateUseCase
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
 * Templates on real files: Obsidian's `templates.json` read from a temporary vault, the templates
 * folder made with its example, and a note filled from a template by the real adapters, in a real time zone.
 */
@OptIn(ExperimentalPathApi::class)
class TemplatesOnDiskTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = FakeAppDispatchers(testDispatcher)
    private val vault = Files.createTempDirectory(TEMP_PREFIX)
    private val vaultPath = vault.toString()
    private val settings = ObsidianVaultSettingsReader(
        FileSystem.SYSTEM,
        dispatchers
    )
    private val operations = OkioNoteFileOperations(
        FileSystem.SYSTEM,
        dispatchers
    )
    private val store = OkioNoteContentStore(
        FileSystem.SYSTEM,
        dispatchers,
        NioNoteFileAttributes()
    )

    @AfterTest
    fun deleteVault() {
        vault.deleteRecursively()
    }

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

            val applied = ApplyTemplateUseCase(
                fillTemplate = fillTemplate(),
                noteContentStore = store
            )(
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
        private const val TEMP_PREFIX = "notekea-templates"

        // Written on Windows: the new note still uses one kind of line break.
        private const val EXAMPLE = "---\r\ntags: meeting\r\n---\r\n# {{title}}\r\n{{date}} {{time}}\r\n"
    }
}
