package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.DonePlan
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.appearance.domain.ColorTheme
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chat's actions carried out on fakes of the vault: each change written as planned and taken back by Undo. */
class VaultActionRunnerTest {
    private val vault = ChatRunnerFixture()
    private val store = vault.store
    private val operations = vault.operations
    private val trash = vault.trash
    private val appearance = vault.appearance
    private val runner = vault.runner
    private val notes = listOf(entry(DUNE.value), entry(HOME.value))

    private suspend fun run(vararg steps: ActionStep): DonePlan = (vault.run(notes, *steps) as Outcome.Success).value

    @Test
    fun `a written note, an added line and a property are done, then Undo takes them all back`() = runTest {
        store.texts[DUNE] = "# Dune\n\nDesert politics.\n"
        store.texts[HOME] = "# Home\n"

        val done = run(
            ActionStep(
                ActionKind.WRITE_FROM_NOTES,
                content = listOf(
                    NoteDraft(SUMMARY, "# Summary\n\n- Desert [[Dune]]\n")
                )
            ),
            ActionStep(
                ActionKind.APPEND_TEXT,
                listOf(HOME),
                text = "Read [[Summary]]"
            ),
            ActionStep(
                ActionKind.SET_PROPERTY,
                listOf(DUNE),
                property = "rating",
                value = "5"
            )
        )

        val written = listOf(store.texts[SUMMARY], store.texts[HOME], store.texts[DUNE])

        runner.undo(VAULT, done)

        assertEquals(
            listOf(
                listOf(
                    "# Summary\n\n- Desert [[Dune]]\n",
                    "# Home\n\nRead [[Summary]]\n",
                    "---\nrating: 5\n---\n# Dune\n\nDesert politics.\n"
                ),
                listOf(SUMMARY),
                listOf("# Home\n", "# Dune\n\nDesert politics.\n"),
                done.created to done.changed
            ),
            listOf(
                written,
                trash.trashed.toList(),
                listOf(store.texts[HOME], store.texts[DUNE]),
                listOf(SUMMARY) to listOf(HOME, DUNE)
            )
        )
    }

    @Test
    fun `only the latest twenty plans can be undone, so the journals do not grow with the session`() = runTest {
        store.texts[HOME] = "# Home\n"

        val plans = (1..21).map {
            run(
                ActionStep(
                    ActionKind.APPEND_TEXT,
                    listOf(HOME),
                    text = "Line $it"
                )
            )
        }

        val oldest = runner.undo(
            VAULT,
            plans.first()
        )

        val afterOldest = store.texts[HOME]

        val newest = runner.undo(
            VAULT,
            plans.last()
        )

        // The oldest journal was let go (memory leak hunt): undoing it does nothing, and says it cannot (the
        // code review of 2026-11-13: it said "undone"); the newest still undoes.
        assertEquals(
            listOf<Any>(
                Outcome.Failure(ActionProblem.CannotUndo),
                Outcome.Success(Unit)
            ),
            listOf<Any>(oldest, newest)
        )

        assertEquals(
            listOf(true, false),
            listOf(
                afterOldest.orEmpty().contains("Line 1\n"),
                store.texts[HOME].orEmpty().contains("Line 21")
            )
        )
    }

    @Test
    fun `a note in the way is never overwritten, and the theme changes by its name`() = runTest {
        store.texts[SUMMARY] = "Mine"
        operations.existing += SUMMARY

        val failed = runner.run(
            VAULT,
            listOf(
                ActionStep(
                    ActionKind.CREATE_NOTE,
                    title = "Summary",
                    content = listOf(
                        NoteDraft(SUMMARY, "Theirs")
                    )
                )
            ),
            notes
        )

        val isKnown = runner.setTheme("Forest")

        assertEquals(
            Triple(true, "Mine", ColorTheme.FOREST),
            Triple(
                failed is Outcome.Failure && isKnown,
                store.texts[SUMMARY],
                appearance.observe().first().theme
            )
        )
    }

    // The code review of 2026-11-13: Undo trashed a note the chat made even after the person wrote in it, and
    // "move it to .." took a note out of the vault.
    @Test
    fun `a note made is not trashed by Undo once the person changed it, and nothing moves out of the vault`() =
        runTest {
            val made = runner.run(
                vaultPath = VAULT,
                steps = listOf(
                    ActionStep(
                        ActionKind.CREATE_NOTE,
                        title = "Summary",
                        content = listOf(
                            NoteDraft(SUMMARY, "Theirs")
                        )
                    )
                ),
                notes = notes
            ) as Outcome.Success

            store.texts[SUMMARY] = "Theirs, and mine since"

            runner.undo(VAULT, made.value)

            val outside = runner.run(
                VAULT,
                listOf(
                    ActionStep(
                        ActionKind.MOVE,
                        listOf(HOME),
                        target = RelativePath("..")
                    )
                ),
                notes
            )

            assertEquals(
                listOf<Any?>(emptyList<RelativePath>(), true),
                listOf(trash.trashed, outside is Outcome.Failure)
            )
        }

    @Test
    fun `a plan that fails halfway takes back what it did, and an append with no note fails`() = runTest {
        store.texts[HOME] = "# Home\n"
        store.texts[SUMMARY] = "Mine"
        operations.existing += SUMMARY

        val halfway = runner.run(
            VAULT,
            listOf(
                ActionStep(ActionKind.APPEND_TEXT, listOf(HOME), text = "Added"),
                ActionStep(
                    ActionKind.CREATE_NOTE,
                    title = "Summary",
                    content = listOf(
                        NoteDraft(SUMMARY, "Theirs")
                    )
                )
            ),
            notes
        )

        val nowhere = runner.run(
            VAULT,
            listOf(
                ActionStep(
                    ActionKind.APPEND_TEXT,
                    listOf(MISSING),
                    text = "Lost"
                )
            ),
            notes
        )

        assertEquals(
            Triple(true, "# Home\n", true),
            Triple(
                halfway is Outcome.Failure,
                store.texts[HOME],
                nowhere is Outcome.Failure
            )
        )
    }

    private companion object {
        const val VAULT = "/vault"
        val DUNE = RelativePath("Books/Dune.md")
        val HOME = RelativePath("Home.md")
        val SUMMARY = RelativePath("Books/Summary.md")
        val MISSING = RelativePath("Gone.md")
    }
}
