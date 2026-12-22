package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.AddTagUseCase
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.query.data.GhostQueryJsonReader
import app.notekea.query.domain.BuildQueryCatalogUseCase
import app.notekea.query.domain.QueryYaml
import app.notekea.query.domain.RunQueryUseCase
import app.notekea.query.domain.TranslateQueryUseCase
import app.notekea.shell.data.chat.VaultActionFinder
import app.notekea.tasks.domain.ListTasksUseCase
import app.notekea.tasks.domain.SetTaskDoneUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/**
 * What the chat finds and checks in the vault (the bug hunt of 2026-11-17): "Pay rent" checked the task "Pay", as
 * the first task whose words the step's held was taken; and a request no property answers came back as every note.
 */
class VaultActionFinderTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val apply = ApplyLinkUpdatesUseCase(store)
    private val setProperty = SetPropertyUseCase(store, apply)
    private val home = RelativePath("Home.md")

    private val finder = VaultActionFinder(
        TranslateQueryUseCase(engine, GhostQueryJsonReader()),
        BuildQueryCatalogUseCase(),
        RunQueryUseCase(),
        QueryYaml(),
        ListTasksUseCase(),
        SetTaskDoneUseCase(store, apply),
        setProperty,
        AddTagUseCase(store, setProperty),
        NoteTextCache(store),
        JetBrainsMarkdownLinkFinder(),
        FakeLocalCalendar(),
        FakeClock(Instant.parse("2026-11-17T09:00:00Z"))
    )

    @Test
    fun `the task of the step's words is checked, not a shorter one they hold nor an empty one`() = runTest {
        store.texts[home] = "- [ ] \n- [ ] Pay\n- [ ] Pay rent\n"

        val note = entry(
            home.value,
            metadata = NoteMetadata.NONE.copy(
                tasks = listOf(
                    task(3, 6, ""),
                    task(10, 16, "Pay"),
                    task(20, 31, "Pay rent")
                )
            )
        )

        finder.completeTask(
            VAULT,
            ActionStep(
                ActionKind.COMPLETE_TASK,
                listOf(home),
                text = "Pay rent"
            ),
            note.metadata.tasks
        )

        assertEquals(
            "- [ ] \n- [ ] Pay\n- [x] Pay rent\n",
            store.texts[home]
        )
    }

    @Test
    fun `a task copied with its day is found, and of two it holds the longer one`() = runTest {
        store.texts[home] = "- [ ] Buy milk\n- [ ] Buy milk and eggs 📅 2027-01-05\n"

        val note = entry(
            home.value,
            metadata = NoteMetadata.NONE.copy(
                tasks = listOf(
                    task(3, 14, "Buy milk"),
                    task(18, 52, "Buy milk and eggs")
                )
            )
        )

        finder.completeTask(
            VAULT,
            ActionStep(
                ActionKind.COMPLETE_TASK,
                listOf(home),
                text = "Buy milk and eggs 📅 2027-01-05"
            ),
            note.metadata.tasks
        )

        assertEquals(
            "- [ ] Buy milk\n- [x] Buy milk and eggs 📅 2027-01-05\n",
            store.texts[home]
        )
    }

    @Test
    fun `a second tag on a note keeps the first, read from the note and not from the index`() = runTest {
        store.texts[home] = "---\ntags: [x]\n---\n# Home\n"
        val notes = listOf(entry(home.value))

        listOf("a", "b", "A").forEach { tag ->
            finder.setProperty(
                VAULT,
                ActionStep(ActionKind.ADD_TAG, listOf(home), tag = tag),
                home,
                notes
            )
        }

        assertEquals(
            "---\ntags: [x, a, b]\n---\n# Home\n",
            store.texts[home]
        )
    }

    @Test
    fun `a request the model turns into no filter and no order is no choice by properties`() = runTest {
        engine.reply = { """{"filters":[]}""" }

        val found = finder.find(
            VAULT,
            ActionStep(
                ActionKind.FIND_NOTES,
                request = "projects that still have open tasks"
            ),
            listOf(entry(home.value))
        )

        assertEquals(
            Outcome.Failure(ActionProblem.UnknownQuery(null)),
            found
        )
    }

    @Test
    fun `no priority is every note when none writes one yet, in a folder named by its own name`() = runTest {
        engine.reply = { NO_PRIORITY }

        val found = finder.find(
            vaultPath = VAULT,
            step = ActionStep(
                ActionKind.FIND_NOTES,
                request = "projects with no priority"
            ),
            notes = listOf(entry("Work/Projects/Garden.md"), entry(home.value))
        ) as Outcome.Success

        assertEquals(
            listOf("Work/Projects/Garden.md"),
            found.value.rows.map { it.note.value }
        )
    }

    // The 12B's blind pool, 2026-11-29: "socios con status activo" found none, as no socio's note has status, and
    // the model asked for status again until its steps ran out.
    @Test
    fun `a query that finds nothing says which properties the notes of its folder do have`() = runTest {
        engine.reply = {
            """{"filters":[{"property":"","condition":"in folder","value":"Socios"},""" +
                """{"property":"status","condition":"is","value":"activo"}]}"""
        }

        fun member(path: String, keys: List<String>) = entry(
            path,
            metadata = NoteMetadata.NONE.copy(
                properties = keys.map {
                    NoteProperty(
                        it,
                        PropertyValue.Text("1")
                    )
                }
            )
        )

        val found = finder.find(
            vaultPath = VAULT,
            step = ActionStep(
                ActionKind.FIND_NOTES,
                request = "socios con status activo"
            ),
            notes = listOf(
                member(
                    "Socios/Aurelio Cruz.md",
                    listOf("socio", "comunidad")
                ),
                member("Socios/Bartolo García.md", listOf("socio")),
                member("Proyectos/Casa.md", listOf("status"))
            )
        ) as Outcome.Success

        assertEquals(
            listOf("socio", "comunidad"),
            found.value.nearby
        )
    }

    // A7: "call" ticked "Call mom" of "Call mom" and "Call dentist".
    @Test
    fun `of two tasks the words fit alike neither is ticked, and the step fails`() = runTest {
        store.texts[home] = "- [ ] Call mom\n- [ ] Call dentist\n"

        val done = finder.completeTask(
            VAULT,
            ActionStep(ActionKind.COMPLETE_TASK, listOf(home), text = "call"),
            listOf(
                task(3, 14, "Call mom"),
                task(18, 33, "Call dentist")
            )
        )

        assertEquals(
            listOf<Any?>(
                Outcome.Failure(ActionProblem.UnknownTask("call")),
                "- [ ] Call mom\n- [ ] Call dentist\n"
            ),
            listOf(done, store.texts[home])
        )
    }

    // A8: a zip code lost its zero and a phone its plus in any YAML reader.
    @Test
    fun `only a plain decimal is written as a number, text that looks like one stays text`() = runTest {
        val written = listOf("08001", "007", "0.5", "42").map { value ->
            store.texts[home] = "# Home\n"

            finder.setProperty(
                VAULT,
                ActionStep(
                    ActionKind.SET_PROPERTY,
                    listOf(home),
                    property = "code",
                    value = value
                ),
                home,
                emptyList()
            )

            store.texts[home].orEmpty().lines()[1]
        }

        assertEquals(
            listOf(
                "code: \"08001\"",
                "code: \"007\"",
                "code: 0.5",
                "code: 42"
            ),
            written
        )
    }

    // T14: "tomorrow" is no period here, and its tasks were every open task, shown as tomorrow's.
    @Test
    fun `a period of no name here is no period`() = runTest {
        val found = finder.find(
            vaultPath = VAULT,
            step = ActionStep(ActionKind.SHOW_TASKS, period = "tomorrow"),
            notes = emptyList()
        ) as Outcome.Success

        assertEquals(null, found.value.period)
    }

    private fun task(
        state: Int,
        end: Int,
        text: String
    ) = NoteTask(state, end, text, false)

    private companion object {
        const val NO_PRIORITY = """{"filters":[{"property":"","condition":"in folder","value":"Projects"},""" +
            """{"property":"priority","condition":"is empty","value":""}]}"""
    }
}
