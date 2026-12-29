package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.NearbyNotes
import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteScanner
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.AddTagUseCase
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.wikiPath
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.query.data.GhostQueryJsonReader
import app.notekea.query.domain.BuildQueryCatalogUseCase
import app.notekea.query.domain.QueryYaml
import app.notekea.query.domain.RunQueryUseCase
import app.notekea.query.domain.TranslateQueryUseCase
import app.notekea.shell.data.chat.VaultActionFinder
import app.notekea.suggestions.domain.FindSuggestionsUseCase
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.VaultLook
import app.notekea.tasks.domain.ListTasksUseCase
import app.notekea.tasks.domain.SetTaskDoneUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** What the chat finds in the vault: a task by all its words, and no property answer is not every note. */
class VaultActionFinderTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val apply = ApplyLinkUpdatesUseCase(store)
    private val setProperty = SetPropertyUseCase(store, apply)
    private val home = RelativePath("Home.md")
    private val scanner = FakeNoteScanner()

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
        scanner,
        FakeVaultSettingsReader(templates = TemplateSettings.DEFAULT),
        FakeLocalCalendar(),
        FakeClock(Instant.parse("2026-11-17T09:00:00Z")),
        JetBrainsMarkdownLinkFinder()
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

        listOf("a", "b", "A").forEach { tag ->
            finder.setProperty(
                VAULT,
                ActionStep(ActionKind.ADD_TAG, listOf(home), tag = tag),
                home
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
    fun `a filter by a property none of a folder's notes has gives those notes, as the filter tells none apart`() =
        runTest {
            val nearby = nearbyOf(
                IN_SOCIOS,
                """{"property":"status","condition":"is","value":"activo"}""",
                notes = listOf(
                    noted("Socios/Aurelio Cruz.md", "socio" to "1", "comunidad" to "1"),
                    noted("Socios/Bartolo García.md", "socio" to "1", "status" to ""),
                    noted("Proyectos/Casa.md", "status" to "activo")
                )
            )

            assertEquals(
                NearbyNotes(
                    listOf("socio", "comunidad", "status"),
                    listOf("status"),
                    listOf("Socios/Aurelio Cruz.md", "Socios/Bartolo García.md").map(::RelativePath)
                ),
                nearby
            )
        }

    @Test
    fun `the notes given still pass the other filters`() = runTest {
        val nearby = nearbyOf(
            IN_SOCIOS,
            """{"property":"status","condition":"is","value":"activo"}""",
            """{"property":"ciudad","condition":"is","value":"Lugo"}""",
            notes = listOf(
                noted("Socios/Aurelio Cruz.md", "ciudad" to "Lugo"),
                noted("Socios/Bartolo García.md", "ciudad" to "Vigo"),
                noted("Proyectos/Casa.md", "status" to "activo")
            )
        )

        assertEquals(
            listOf("status") to listOf(RelativePath("Socios/Aurelio Cruz.md")),
            nearby?.let { it.lacking to it.notes }
        )
    }

    @Test
    fun `a property one of the folder's notes has tells them apart, so none is given`() = runTest {
        val nearby = nearbyOf(
            IN_SOCIOS,
            """{"property":"status","condition":"is","value":"activo"}""",
            notes = listOf(
                noted("Socios/Aurelio Cruz.md", "status" to "baja"),
                noted("Socios/Bartolo García.md", "socio" to "1")
            )
        )

        assertEquals(NearbyNotes(listOf("status", "socio")), nearby)
    }

    @Test
    fun `with no folder nor tag in the query, none is given`() = runTest {
        val status = """{"property":"status","condition":"is","value":"activo"}"""
        assertEquals(null, nearbyOf(status, notes = listOf(noted("Proyectos/Casa.md", "status" to "baja"))))
    }

    // A tag the vault lacks chose no note, and the answer was told only that nothing matched.
    @Test
    fun `a tag no note has is said to be the reason`() = runTest {
        engine.reply = { """{"filters":[{"property":"","condition":"has tag","value":"socio"}]}""" }

        val found = finder.find(
            VAULT,
            ActionStep(ActionKind.FIND_NOTES, request = "notes tagged socio"),
            listOf(noted("Proyectos/Casa.md", "status" to "baja"))
        )

        assertEquals<Any>(Outcome.Failure(ActionProblem.UnknownTag("socio")), found)
    }

    // What a query of [filters] that finds nothing among [notes] gives of the notes near it.
    private suspend fun nearbyOf(vararg filters: String, notes: List<NoteEntry>): NearbyNotes? {
        engine.reply = { """{"filters":[${filters.joinToString()}]}""" }

        val found = finder.find(
            VAULT,
            ActionStep(ActionKind.FIND_NOTES, request = "socios con status activo"),
            notes
        ) as Outcome.Success

        assertEquals(emptyList(), found.value.rows)
        return found.value.nearby
    }

    private fun noted(path: String, vararg properties: Pair<String, String>): NoteEntry = entry(
        path,
        metadata = NoteMetadata.NONE.copy(
            properties = properties.map { (key, value) -> NoteProperty(key, PropertyValue.Text(value)) }
        )
    )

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

    // Its task was the only one when the card was shown: one written since, nothing says which it was.
    @Test
    fun `of two tasks written the same neither is ticked when nothing says which`() = runTest {
        val note = "- [ ] Call mom\n- [ ] Call mom\n"
        store.texts[home] = note

        finder.completeTask(
            VAULT,
            ActionStep(ActionKind.COMPLETE_TASK, listOf(home), text = "Call mom"),
            listOf(task(3, 14, "Call mom"), task(18, 29, "Call mom"))
        )

        assertEquals(note, store.texts[home])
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
                home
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

    // Both the chat and the suggestions told of broken links, each by its own rule, and their counts differed.
    @Test
    fun `the broken links are the suggestions', and making their notes mends them all`() = runTest {
        store.texts[home] = "[[Hogao]] [[hogao|again]] [soup](Recipes/Soup.md) [[Ideas]] [[#Steps]] [[pic.png]] " +
            "[[LICENSE]] [[Release 1.2]] [[Dr. Ruiz]] [[Rent.pdf]] [[menu.zip]] " +
            "[web](https://a.b/Page) [[2026-12-24]] [day](journal/2026-12-25.md) [arepas](Recipes/Arepas.md)"

        store.texts[RelativePath("Recipes/Arepas.md")] =
            "[sauce](Hogao%20rojo.md) [home](../Home.md) [v2](<Soup v1.2.md>)"

        scanner.addAttachment(file("LICENSE"))
        store.texts[RelativePath("Templates/Daily.md")] = "[[Nobody]]"
        store.texts[RelativePath("Work/Ideas.md")] = ""
        store.texts[RelativePath("House/Ideas.md")] = ""

        val notes = store.texts.keys.map { entry(it.value) }

        val look = VaultLook(
            notes,
            NoteTextCache(store).textsOf(VAULT, notes),
            scanner.attachments.keys,
            CalendarDate(2026, 11, 17),
            DailyNoteSettings.DEFAULT,
            TemplateSettings.DEFAULT.folder
        )

        val suggested = FindSuggestionsUseCase(
            JetBrainsMarkdownLinkFinder(),
            JetBrainsMarkdownMentionFinder()
        )(look, setOf(SuggestionKind.BROKEN_LINKS)).map { it.path.value to (it as Suggestion.BrokenLink).target }

        val listed = brokenIn(notes)

        val made = listed.map { (source, target) ->
            val path = wikiPath(target, RelativePath(source))?.value
            entry(path + RelativePath.MARKDOWN_EXTENSION)
        }

        assertEquals(
            listOf(
                "Home.md" to "Hogao",
                "Home.md" to "Recipes/Soup",
                "Home.md" to "Release 1.2",
                "Home.md" to "Dr. Ruiz",
                "Recipes/Arepas.md" to "Recipes/Hogao rojo",
                "Recipes/Arepas.md" to "Recipes/Soup v1.2"
            ),
            listed
        )

        assertEquals(listed, suggested)
        assertEquals(emptyList(), brokenIn(notes + made))
    }

    private suspend fun brokenIn(notes: List<NoteEntry>): List<Pair<String, String>> {
        val found = finder.find(VAULT, ActionStep(ActionKind.LIST_BROKEN_LINKS), notes) as Outcome.Success
        return found.value.rows.map { it.note.value to it.cells.single() }
    }

    private fun task(
        state: Int,
        end: Int,
        text: String
    ) = NoteTask(state, end, text, false)

    private companion object {
        const val NO_PRIORITY = """{"filters":[{"property":"","condition":"in folder","value":"Projects"},""" +
            """{"property":"priority","condition":"is empty","value":""}]}"""

        const val IN_SOCIOS = """{"property":"","condition":"in folder","value":"Socios"}"""
    }
}
