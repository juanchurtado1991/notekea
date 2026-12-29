package app.notekea.core.notes.domain

import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.FakeCalendarLanguages
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.core.notes.domain.templates.Templates
import app.notekea.templates.domain.CreateTemplatesFolderUseCase
import app.notekea.tree.domain.ApplyTemplateUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class TemplateUseCasesTest {
    private val settings = FakeVaultSettingsReader()
    private val operations = FakeNoteFileOperations()
    private val store = FakeNoteContentStore()
    private val fillTemplate = FillTemplateUseCase(
        settings,
        store,
        FakeLocalCalendar(2),
        FakeClock(Instant.parse("2026-10-27T07:05:00Z"))
    )
    private val meeting = RelativePath("templates/Meeting notes.md")

    @Test
    fun `a template's text after a closing line that ended the file leaves the properties in place`() = runTest {
        val note = RelativePath("Untitled.md")
        store.texts[note] = "---\na: 1\n---"
        store.texts[meeting] = "# {{title}}\n"

        ApplyTemplateUseCase(fillTemplate, store)(
            VAULT,
            note,
            meeting
        )

        assertEquals(
            "---\na: 1\n---\n# Untitled\n",
            store.texts[note]
        )
    }

    // The template was written over what was saved between the note's reading and its writing.
    @Test
    fun `a note saved as its template is about to be written keeps what was saved`() = runTest {
        val note = RelativePath("Untitled.md")
        store.texts[meeting] = "# {{title}}\n"
        store.texts[note] = "Written meanwhile."
        store.staleReads += listOf("# {{title}}\n", "")

        val applied = ApplyTemplateUseCase(fillTemplate, store)(VAULT, note, meeting)

        assertEquals(
            listOf<Any?>(Outcome.Failure(NotesError.ChangedOnDisk(note.value)), "Written meanwhile."),
            listOf(applied, store.texts[note])
        )
    }

    @Test
    fun `a template's properties that end its file stay properties above the note's text`() = runTest {
        val note = RelativePath("Untitled.md")
        store.texts[note] = "Some text"
        store.texts[meeting] = "---\ntags: meeting\n---"

        ApplyTemplateUseCase(fillTemplate, store)(
            VAULT,
            note,
            meeting
        )

        assertEquals(
            "---\ntags: meeting\n---\nSome text",
            store.texts[note]
        )
    }

    @Test
    fun `a template is filled in with the title, and now where the user is in the vault's formats`() = runTest {
        store.texts[meeting] = "---\ntags: meeting\n---\n# {{title}}\n{{date}} at {{time}}\n"

        val defaults = fillTemplate(VAULT, meeting, "Team sync")

        settings.templates = TemplateSettings(
            "templates",
            "DD/MM/YYYY",
            "h:mm A"
        )

        val vaults = fillTemplate(VAULT, meeting, "Team sync")

        assertEquals(
            listOf(
                NoteDocument.fromText(
                    "---\ntags: meeting\n---\n# Team sync\n2026-10-27 at 09:05\n"
                ),
                NoteDocument.fromText(
                    "---\ntags: meeting\n---\n# Team sync\n27/10/2026 at 9:05 AM\n"
                )
            ),
            listOf(defaults, vaults).map { (it as Outcome.Success).value }
        )
    }

    // Held-out 20 (2026-12-12): a meeting note made for tomorrow was dated today. The day the note is for fills
    // the date; the time stays now.
    @Test
    fun `a template filled for another day is dated that day`() = runTest {
        store.texts[meeting] = "date: {{date}}\n# {{title}}\n"

        val filled = fillTemplate(
            VAULT,
            meeting,
            "Call with Marta",
            CalendarDate(2026, 10, 28)
        )

        assertEquals(
            Outcome.Success(
                NoteDocument.fromText("date: 2026-10-28\n# Call with Marta\n")
            ),
            filled
        )
    }

    @Test
    fun `a template that cannot be read fails, and applying it leaves the note alone`() = runTest {
        val note = RelativePath("Untitled.md")
        store.texts[note] = ""

        val applied = ApplyTemplateUseCase(fillTemplate = fillTemplate, noteContentStore = store)(
            VAULT,
            note,
            meeting
        )

        assertEquals(
            Outcome.Failure(error = NotesError.EntryMissing(meeting.value)) to "",
            applied to store.texts[note]
        )
    }

    @Test
    fun `a new note made from a template becomes the template, titled with the note's name`() = runTest {
        val note = RelativePath("Projects/Kickoff.md")
        store.texts[meeting] = "---\ntags: meeting\n---\n# {{title}}\n"
        store.texts[note] = ""

        val applied = ApplyTemplateUseCase(
            fillTemplate = fillTemplate,
            noteContentStore = store
        )(VAULT, note, meeting)

        assertEquals(
            Outcome.Success(value = Unit) to "---\ntags: meeting\n---\n# Kickoff\n",
            applied to store.texts[note]
        )
    }

    @Test
    fun `the templates folder is made with its example once, in the folder the vault's settings name`() = runTest {
        settings.templates = TemplateSettings.DEFAULT.copy("Meta/Templates")

        val createFolder = CreateTemplatesFolderUseCase(
            settings,
            operations,
            store
        )

        val first = createFolder(
            VAULT,
            "Meeting notes",
            "# {{title}}\n"
        )

        val example = RelativePath("Meta/Templates/Meeting notes.md")
        operations.existing += example
        store.texts[example] = "edited"

        val second = createFolder(
            VAULT,
            "Meeting notes",
            "# {{title}}\n"
        )

        assertEquals(
            listOf(Outcome.Success(example), Outcome.Success(example)) to
                listOf("Meta", "Meta/Templates", example.value) to "edited",
            listOf(first, second) to operations.existing.map { it.value } to
                store.texts[example]
        )
    }

    // A template listed while it was still empty inserted nothing (1.12-01, about 1 run in 30 under load).
    @Test
    fun `the example never exists without its text`() = runTest {
        val example = RelativePath("templates/Meeting notes.md")
        store.refused += example

        val createFolder = CreateTemplatesFolderUseCase(
            settings,
            operations,
            store
        )

        val outcome = createFolder(
            VAULT,
            "Meeting notes",
            "# {{title}}\n"
        )

        assertEquals(
            Outcome.Failure(error = NotesError.OperationFailed(example.value)) to false,
            outcome to (example in operations.existing)
        )
    }

    // The same template said "octubre" in the day's note and "October" in any other.
    @Test
    fun `a template is filled in the language the vault names its days in`() = runTest {
        store.texts[meeting] = "{{date:D MMMM}}\n"
        settings.dailyNotes = DailyNoteSettings("Diario", "D MMMM YYYY", null, listOf(FakeCalendarLanguages.SPANISH))

        assertEquals(
            Outcome.Success(NoteDocument.fromText("27 octubre\n")),
            fillTemplate(VAULT, meeting, "Team sync")
        )
    }
}
