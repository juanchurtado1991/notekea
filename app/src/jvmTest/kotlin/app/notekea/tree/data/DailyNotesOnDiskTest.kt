package app.notekea.tree.data

import app.notekea.core.data.JvmCalendarLanguages
import app.notekea.core.data.JvmLocalCalendar
import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.CalendarLanguages
import app.notekea.core.notes.data.LanguageAwareSettingsReader
import app.notekea.core.notes.data.NioNoteFileAttributes
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.data.ObsidianVaultSettingsReader
import app.notekea.core.notes.data.OkioNoteContentStore
import app.notekea.core.notes.data.OkioNoteFileOperations
import app.notekea.core.notes.data.OkioNoteScanner
import app.notekea.core.notes.data.VaultOnDiskTestBase
import app.notekea.core.notes.di.jvmCoreNotesModule
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.templates.DailyNoteLanguages
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.tree.domain.FollowedLink
import app.notekea.tree.domain.OpenDailyNoteUseCase
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.time.ZoneId
import java.util.Locale
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * Daily notes on real files: Obsidian's `daily-notes.json` read from a temporary vault, and today's
 * note created there by the real adapters, in a real time zone.
 */
class DailyNotesOnDiskTest : VaultOnDiskTestBase() {
    private val locks = NoteLocks()
    private val settings = LanguageAwareSettingsReader(
        ObsidianVaultSettingsReader(
            FileSystem.SYSTEM,
            dispatchers
        ),
        OkioNoteScanner(FileSystem.SYSTEM, dispatchers),
        DailyNoteLanguages(JvmCalendarLanguages(Locale.US)),
        dispatchers
    )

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

    @Test
    fun `today's note is opened by the path the vault has, whatever case the settings write it in`() =
        runTest(testDispatcher) {
            vault.resolve("Journal").createDirectories()
            val openToday = openDailyNote("UTC")

            val opened = listOf(openToday(vaultPath, null), openToday(vaultPath, null))

            val note = RelativePath("Journal/2026-10-26.md")
            assertEquals(listOf(true, false).map { Outcome.Success(FollowedLink(note, it)) }, opened)
        }

    @Test
    fun `a vault that names its days in another language gets no second note of a day`() = runTest(testDispatcher) {
        vault.resolve(".obsidian").createDirectories()
        vault.resolve(".obsidian/daily-notes.json").writeText("""{"folder":"","format":"dddd D MMMM YYYY"}""")
        vault.resolve("lundi 26 octobre 2026.md").writeText("Mes notes")
        val openToday = openDailyNote("UTC")

        val opened = listOf(null, CalendarDate(2026, 12, 23)).map { openToday(vaultPath, it) }

        assertEquals(
            listOf(
                FollowedLink(RelativePath("lundi 26 octobre 2026.md"), false),
                FollowedLink(RelativePath("mercredi 23 décembre 2026.md"), true)
            ).map { Outcome.Success(it) } to "Mes notes",
            opened to vault.resolve("lundi 26 octobre 2026.md").readText()
        )
    }

    // The review of the word lists: Obsidian in Arabic, Persian or Hindi writes a date without names in its digits too.
    @Test
    fun `a vault that writes its days in other digits gets the next one in them, with its folders`() =
        runTest(testDispatcher) {
            vault.resolve(".obsidian").createDirectories()

            vault.resolve(".obsidian/daily-notes.json").writeText(
                """{"folder":"","format":"YYYY/YYYY-MM-DD","template":"Day"}"""
            )

            vault.resolve("Day.md").writeText("# {{date:D/M}}")
            vault.resolve("٢٠٢٦").createDirectories()
            vault.resolve("٢٠٢٦/٢٠٢٦-١٠-٢٥.md").writeText("ملاحظات")
            val openToday = openDailyNote("UTC")

            val opened = listOf(CalendarDate(2026, 10, 25), null, null).map { openToday(vaultPath, it) }
            val today = RelativePath("٢٠٢٦/٢٠٢٦-١٠-٢٦.md")

            assertEquals(
                listOf(
                    FollowedLink(RelativePath("٢٠٢٦/٢٠٢٦-١٠-٢٥.md"), false),
                    FollowedLink(today, true),
                    FollowedLink(today, false)
                ).map { Outcome.Success(it) } to "# ٢٦/١٠",
                opened to vault.resolve(today.value).readText()
            )
        }

    // With the calendar's own names, those the app has.
    @Test
    fun `a day named in Arabic gets no second note, and the next is named as it is`() = runTest(testDispatcher) {
        vault.resolve(".obsidian").createDirectories()
        vault.resolve(".obsidian/daily-notes.json").writeText("""{"folder":"","format":"D MMMM YYYY"}""")
        vault.resolve("٢٦ أكتوبر ٢٠٢٦.md").writeText("ملاحظات")
        val openToday = openDailyNote("UTC")

        val opened = listOf(null, CalendarDate(2026, 12, 25)).map { openToday(vaultPath, it) }

        assertEquals(
            listOf(
                FollowedLink(RelativePath("٢٦ أكتوبر ٢٠٢٦.md"), false),
                FollowedLink(RelativePath("٢٥ ديسمبر ٢٠٢٦.md"), true)
            ).map { Outcome.Success(it) },
            opened
        )
    }

    // Obsidian in Arabic, Persian or Kurdish writes the comma of the format as "،".
    @Test
    fun `a day written with another script's comma gets no second note`() = runTest(testDispatcher) {
        vault.resolve(".obsidian").createDirectories()
        vault.resolve(".obsidian/daily-notes.json").writeText("""{"folder":"","format":"dddd, D MMMM YYYY"}""")
        val monday = RelativePath("الاثنين، ٢٦ أكتوبر ٢٠٢٦.md")
        vault.resolve(monday.value).writeText("ملاحظات")

        val opened = openDailyNote("UTC")(vaultPath, null)

        assertEquals(Outcome.Success(FollowedLink(monday, false)), opened)
    }

    @Test
    fun `a day in a country's own months, or beside text that is no weekday, is asked about before a second note`() =
        runTest(testDispatcher) {
            vault.resolve(".obsidian").createDirectories()
            val openToday = openDailyNote("UTC")

            val opened = listOf(
                "D MMMM YYYY" to "٢٦ شهر البلد ٢٠٢٦",
                "YYYY-MM-DD dddd" to "2026-10-26 Reunión con Ana",
                "YYYY-MM-DD" to "2026-10-26 Reunión con Ana"
            ).mapIndexed { index, (format, name) ->
                vault.resolve("$index").createDirectories()

                vault.resolve(".obsidian/daily-notes.json").writeText("""{"folder":"$index","format":"$format"}""")
                vault.resolve("$index/$name.md").writeText("Mine")
                openToday(vaultPath, null)
            }

            val day = CalendarDate(2026, 10, 26)
            val country = RelativePath("0/٢٦ شهر البلد ٢٠٢٦.md")
            val meeting = RelativePath("1/2026-10-26 Reunión con Ana.md")

            assertEquals(
                listOf(
                    Outcome.Failure(NotesError.DayUnclear(day, listOf(country))),
                    Outcome.Failure(NotesError.DayUnclear(day, listOf(meeting))),
                    Outcome.Success(FollowedLink(RelativePath("2/2026-10-26.md"), true))
                ),
                opened
            )
        }

    @Test
    fun `the app's own settings reader reads the days in the vault's language`() = runTest(testDispatcher) {
        vault.resolve(".obsidian").createDirectories()
        vault.resolve(".obsidian/daily-notes.json").writeText("""{"folder":"","format":"dddd D MMMM YYYY"}""")
        vault.resolve("lundi 26 octobre 2026.md").writeText("Mes notes")

        val platform = module {
            single<AppDispatchers> { dispatchers }
            single<CalendarLanguages> { JvmCalendarLanguages(Locale.US) }
        }

        val reader = koinApplication { modules(jvmCoreNotesModule, platform) }.koin.get<VaultSettingsReader>()

        assertEquals(
            CalendarDate(2026, 10, 26),
            DailyNotes().dateOf(RelativePath("lundi 26 octobre 2026.md"), reader.dailyNotesOrDefault(vaultPath))
        )
    }

    private fun openDailyNote(zone: String): OpenDailyNoteUseCase = OpenDailyNoteUseCase(
        settings,
        OkioNoteFileOperations(
            FileSystem.SYSTEM,
            dispatchers,
            locks
        ),
        OkioNoteContentStore(
            FileSystem.SYSTEM,
            dispatchers,
            NioNoteFileAttributes(),
            locks
        ),
        JvmLocalCalendar({ ZoneId.of(zone) }),
        FakeClock(Instant.parse("2026-10-26T20:00:00Z"))
    )
}
