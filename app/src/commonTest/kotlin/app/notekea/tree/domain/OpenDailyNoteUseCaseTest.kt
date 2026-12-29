package app.notekea.tree.domain

import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.domain.time.FakeCalendarLanguages
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.Templates
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class OpenDailyNoteUseCaseTest {
    private val settings = FakeVaultSettingsReader()
    private val operations = FakeNoteFileOperations()
    private val store = FakeNoteContentStore()
    private val calendar = FakeLocalCalendar()
    private val clock = FakeClock(Instant.parse("2026-10-26T23:30:00Z"))
    private val openDailyNote = OpenDailyNoteUseCase(
        settings,
        operations,
        store,
        calendar,
        clock
    )

    @Test
    fun `without Obsidian's settings today's note is created empty in Journal, then opened as it is`() = runTest {
        val first = openDailyNote(VAULT)
        val second = openDailyNote(VAULT)

        assertEquals(
            Triple(
                Outcome.Success(
                    FollowedLink(TODAY, true)
                ),
                Outcome.Success(
                    FollowedLink(TODAY, false)
                ),
                setOf(RelativePath("journal"), TODAY)
            ),
            Triple(first, second, operations.existing.toSet())
        )
    }

    @Test
    fun `today is the date where the user is, on either side of midnight in UTC`() = runTest {
        val dates = listOf(-5, 0, 2).map { offset ->
            calendar.offsetHours = offset
            (openDailyNote(vaultPath = VAULT) as Outcome.Success).value.path.value
        }

        assertEquals(
            listOf(
                "journal/2026-10-26.md",
                "journal/2026-10-26.md",
                "journal/2026-10-27.md"
            ),
            dates
        )
    }

    @Test
    fun `the vault's folder, format and template are followed, folders in the name created too`() = runTest {
        settings.dailyNotes =
            DailyNoteSettings(
                "Diary",
                "YYYY/MMMM/dddd D",
                "templates/Day"
            )

        store.texts[RelativePath("templates/Day.md")] =
            "# {{title}}\nWritten at {{time}} on {{date:YYYY-MM-DD}}\n"

        val opened = openDailyNote(
            VAULT,
            CalendarDate(2026, 10, 20)
        )

        val path = RelativePath("Diary/2026/October/Tuesday 20.md")

        assertEquals(
            Triple(
                Outcome.Success(
                    FollowedLink(path, true)
                ),
                setOf("Diary", "Diary/2026", "Diary/2026/October", path.value),
                "# Tuesday 20\nWritten at 23:30 on 2026-10-20\n"
            ),
            Triple(
                opened,
                operations.existing.map { it.value }.toSet(),
                store.texts[path]
            )
        )
    }

    @Test
    fun `a template that is not there leaves the note empty, and a refused creation is reported`() = runTest {
        settings.dailyNotes = DailyNoteSettings(
            "",
            "YYYY-MM-DD",
            "Missing"
        )

        val empty = openDailyNote(VAULT)
        operations.failure = NotesError.OperationFailed("2026-10-27.md")

        val refused = openDailyNote(
            VAULT,
            CalendarDate(2026, 10, 27)
        )

        assertEquals(
            Triple(
                Outcome.Success(
                    FollowedLink(
                        RelativePath("2026-10-26.md"),
                        true
                    )
                ),
                null,
                Outcome.Failure(NotesError.OperationFailed("2026-10-27.md"))
            ),
            Triple(empty, store.texts[RelativePath("2026-10-26.md")], refused)
        )
    }

    // The empty note stayed, and the next time was opened as the day's: its template was never filled in.
    @Test
    fun `a day whose template cannot be written has no note, and gets it filled the next time`() = runTest {
        settings.dailyNotes = DailyNoteSettings("", "YYYY-MM-DD", "Day")
        store.texts[RelativePath("Day.md")] = "# Plan"
        val day = RelativePath("2026-10-26.md")
        store.refused += day

        val refused = openDailyNote(VAULT)
        val left = operations.existing.toSet()
        store.refused.clear()
        val made = openDailyNote(VAULT)

        assertEquals(
            listOf(Outcome.Failure(NotesError.OperationFailed(day.value)), emptySet<RelativePath>(), "# Plan"),
            listOf(refused, left, made.valueOrNull()?.path?.let { store.texts[it] })
        )
    }

    @Test
    fun `a day whose template cannot be read has no note, and says which file it is`() = runTest {
        settings.dailyNotes = DailyNoteSettings("Diary", "YYYY-MM-DD", "Day")
        val template = RelativePath("Day.md")
        store.texts[template] = "# Plan"
        store.unreadable += template

        val refused = openDailyNote(VAULT)

        assertEquals(
            Outcome.Failure(NotesError.Unreadable(template.value)) to emptySet<RelativePath>(),
            refused to operations.existing.toSet()
        )
    }

    @Test
    fun `a day named in another language is opened, and a new one is named and filled in that language`() = runTest {
        settings.dailyNotes = DailyNoteSettings(
            "",
            "dddd D MMMM YYYY",
            "Day",
            listOf(FakeCalendarLanguages.FRENCH, CalendarNames.ENGLISH)
        )

        store.texts[RelativePath("Day.md")] = "# {{date:dddd}}"
        val monday = RelativePath("lundi 26 octobre 2026.md")
        val sunday = RelativePath("Sunday 25 October 2026.md")
        operations.existing += listOf(monday, sunday)

        val opened = listOf(26, 25, 27).map { openDailyNote(VAULT, CalendarDate(2026, 10, it)) }
        val tuesday = RelativePath("mardi 27 octobre 2026.md")

        assertEquals(
            listOf(
                Outcome.Success(FollowedLink(monday, false)),
                Outcome.Success(FollowedLink(sunday, false)),
                Outcome.Success(FollowedLink(tuesday, true))
            ) to "# mardi",
            opened to store.texts[tuesday]
        )
    }

    // The review of the word lists: a day whose name no language would write got a second note.
    @Test
    fun `the note known to be a day's is opened, and a new one that languages fill otherwise is filled in English`() =
        runTest {
            val listed = RelativePath("4th Dezember 2026.md")
            val spanish = listOf(FakeCalendarLanguages.CATALAN, FakeCalendarLanguages.SPANISH)

            settings.dailyNotes = DailyNoteSettings(
                "",
                "Do MMMM YYYY",
                "Day",
                spanish + CalendarNames.ENGLISH,
                spanish,
                mapOf(CalendarDate(2026, 12, 4) to listed)
            )

            store.texts[RelativePath("Day.md")] = "# {{date:dddd}} {{date:MMMM}}"
            operations.existing += listed

            val opened = listOf(CalendarDate(2026, 12, 4), CalendarDate(2026, 10, 27))
                .map { openDailyNote(VAULT, it) }

            val made = RelativePath("27 octubre 2026.md")

            assertEquals(
                listOf(FollowedLink(listed, false), FollowedLink(made, true)).map { Outcome.Success(it) } to
                    "# Tuesday October",
                opened to store.texts[made]
            )
        }

    @Test
    fun `a day that a note may already be gets none until a new one is wanted, and is opened then`() = runTest {
        val day = CalendarDate(2026, 10, 26)
        val unclear = RelativePath("26 تشرين الأول 2026.md")
        settings.dailyNotes = DailyNoteSettings(
            "",
            "D MMMM YYYY",
            null,
            unclear = mapOf(day to listOf(unclear))
        )

        val asked = openDailyNote(VAULT)
        val ofYesterday = openDailyNote(VAULT, newDay = day.plusDays(-1))
        val made = operations.existing.toList()
        val wanted = openDailyNote(VAULT, newDay = day)
        val again = openDailyNote(VAULT)
        val today = RelativePath("26 October 2026.md")

        assertEquals(
            listOf(
                Outcome.Failure(NotesError.DayUnclear(day, listOf(unclear))),
                Outcome.Failure(NotesError.DayUnclear(day, listOf(unclear))),
                emptyList<RelativePath>(),
                Outcome.Success(FollowedLink(today, true)),
                Outcome.Success(FollowedLink(today, false))
            ),
            listOf(asked, ofYesterday, made, wanted, again)
        )
    }

    companion object {
        private val TODAY = RelativePath("journal/2026-10-26.md")
    }
}
