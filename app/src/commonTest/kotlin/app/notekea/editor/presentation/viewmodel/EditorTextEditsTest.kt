package app.notekea.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.ListAction
import app.notekea.editor.domain.ListEditing
import app.notekea.editor.presentation.find.FindState
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.reading.ReadLink
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals

/** Find, modes, tasks, toolbar formats, pickers, list keys and links clicked in Read mode. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorTextEditsTest : EditorViewModelTestBase() {
    @Test
    fun `find counts the matches and moves through them in both directions, wrapping around`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            type("Arepas, arepas and more AREPAS")

            viewModel.onIntent(EditorIntent.OnFindOpen)
            viewModel.onIntent(EditorIntent.OnFindQueryChange("arepas"))
            val first = viewModel.state.value.find
            viewModel.onIntent(EditorIntent.OnFindPrevious)
            val wrapped = viewModel.state.value.find
                ?.current
            viewModel.onIntent(EditorIntent.OnFindNext)

            assertEquals(
                FindState(
                    "arepas",
                    listOf(0..5, 8..13, 24..29),
                    0
                ),
                first
            )

            assertEquals(
                2 to 0,
                wrapped to viewModel.state.value.find
                    ?.current
            )
        }

    @Test
    fun `closing find leaves the current match selected, and edits keep the matches up to date`() =
        runViewModelTest(::viewModel) {
            open(AREPAS)
            type("one two one")
            viewModel.onIntent(EditorIntent.OnFindOpen)
            viewModel.onIntent(EditorIntent.OnFindQueryChange("one"))
            viewModel.onIntent(EditorIntent.OnFindNext)

            type("one two one one")
            val afterEdit = viewModel.state.value.find
            viewModel.onIntent(EditorIntent.OnFindClose)

            assertEquals(
                FindState(
                    "one",
                    listOf(0..2, 8..10, 12..14),
                    1
                ),
                afterEdit
            )

            assertEquals(
                null to TextRange(8, 11),
                viewModel.state.value.find to viewModel.buffer.selection
            )
        }

    // The code review of 2026-12-11: kept by its index, the current match became an earlier one.
    @Test
    fun `text typed above the current match keeps that match current`() = runViewModelTest(::viewModel) {
        open(AREPAS)
        type("foo bar foo baz foo")
        viewModel.onIntent(EditorIntent.OnFindOpen)
        viewModel.onIntent(EditorIntent.OnFindQueryChange("foo"))
        viewModel.onIntent(EditorIntent.OnFindNext)
        viewModel.onIntent(EditorIntent.OnFindNext)

        type("foo foo bar foo baz foo")

        assertEquals(
            20..22,
            viewModel.state.value.find?.run {
                current?.let {
                    matches[it]
                }
            }
        )
    }

    @Test
    fun `a query that is not in the note has no current match`() = runViewModelTest(::viewModel) {
        open(AREPAS)

        viewModel.onIntent(EditorIntent.OnFindOpen)
        viewModel.onIntent(EditorIntent.OnFindQueryChange("pizza"))
        viewModel.onIntent(EditorIntent.OnFindNext)

        assertEquals(
            FindState("pizza", emptyList(), null),
            viewModel.state.value.find
        )
    }

    @Test
    fun `clicking a task checks it in the text, which is saved like any edit`() = runViewModelTest(::viewModel) {
        putOnDisk(TASKS, TASKS_TEXT)

        open(TASKS)

        val flour = viewModel.buffer.text.indexOf(string = "[ ] Buy flour") + 1

        viewModel.onIntent(EditorIntent.OnTaskToggle(flour))
        Snapshot.sendApplyNotifications()
        advanceTimeBy(TWO_SECONDS_MILLIS)
        runCurrent()

        assertEquals(
            "- [x] Buy flour\n- [x] Soak beans\n",
            store.texts.getValue(TASKS)
        )
    }

    @Test
    fun `mod+enter toggles the task on the cursor line`() = runViewModelTest(::viewModel) {
        putOnDisk(TASKS, TASKS_TEXT)

        open(TASKS)

        viewModel.buffer.edit { selection = TextRange(length - 2) }

        viewModel.onIntent(EditorIntent.OnTaskToggleShortcut)

        assertEquals(
            "- [ ] Buy flour\n- [ ] Soak beans\n",
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `a click on what is no longer a task changes nothing`() = runViewModelTest(::viewModel) {
        putOnDisk(TASKS, TASKS_TEXT)

        open(TASKS)

        viewModel.onIntent(EditorIntent.OnTaskToggle(0))
        viewModel.onIntent(EditorIntent.OnTaskToggle(TASKS_TEXT.length + 5))

        assertEquals(
            TASKS_TEXT,
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `a click on a space or an x that is no task's box, or on a task in code, changes nothing`() =
        runViewModelTest(::viewModel) {
            val text = "- [ ] Buy flour\n```\n- [ ] Not a task\n```\nfix\n"
            putOnDisk(TASKS, text)

            open(TASKS)

            listOf(" flour", "[ ] Not", "x\n").forEach {
                val index = text.indexOf(string = it) + if (it.startsWith("[")) 1 else 0
                viewModel.onIntent(EditorIntent.OnTaskToggle(index))
            }

            assertEquals(
                text,
                viewModel.buffer.text.toString()
            )
        }

    @Test
    fun `a toolbar action formats the selection as one edit, saved like typing, and gives the text the keyboard`() =
        runViewModelTest(::viewModel) {
            val effects = collectEffects()

            putOnDisk(TASKS, TASKS_TEXT)

            open(TASKS)
            val flour = TASKS_TEXT.indexOf("flour")

            viewModel.buffer.edit {
                selection = TextRange(
                    flour,
                    flour + "flour".length
                )
            }

            viewModel.onIntent(
                EditorIntent.OnFormat(
                    FormatAction.Wrap(MarkdownSyntax.BOLD, "bold text")
                )
            )

            runCurrent()
            val selected = viewModel.buffer.selection
            Snapshot.sendApplyNotifications()
            advanceTimeBy(TWO_SECONDS_MILLIS)
            runCurrent()

            assertEquals(
                Triple(
                    "- [ ] Buy **flour**\n- [x] Soak beans\n",
                    TextRange(
                        flour + 2,
                        flour + 2 + "flour".length
                    ),
                    listOf<EditorEffect>(EditorEffect.FocusText)
                ),
                Triple(store.texts.getValue(TASKS), selected, effects.toList())
            )
        }

    @Test
    fun `the selection is kept while the quick switcher picks a note, which links it, or comes back on closing`() =
        runViewModelTest(::viewModel) {
            putOnDisk(TASKS, TASKS_TEXT)

            open(TASKS)
            val flour = TASKS_TEXT.indexOf("flour")

            val select = {
                viewModel.buffer.edit {
                    selection = TextRange(
                        flour,
                        flour + "flour".length
                    )
                }
            }

            // The palette takes the keyboard, and the text field drops its selection.
            val pickerTakesFocus = {
                viewModel.buffer.edit { selection = TextRange(0) }
            }

            select()
            viewModel.onIntent(EditorIntent.OnNoteLinkRequest)
            pickerTakesFocus()
            viewModel.onIntent(EditorIntent.OnPickerDismissed)
            val restored = viewModel.buffer.selection
            viewModel.onIntent(EditorIntent.OnNoteLinkRequest)
            pickerTakesFocus()

            val link = FormatAction.NoteLink(
                "Flour",
                RelativePath("Flour.md"),
                viewModel.state.value.notePath
            )

            viewModel.onIntent(EditorIntent.OnNotePicked(link))

            assertEquals(
                TextRange(
                    start = flour,
                    end = flour + "flour".length
                ) to
                    "- [ ] Buy [[Flour|flour]]\n- [x] Soak beans\n",
                restored to viewModel.buffer.text.toString()
            )
        }

    @Test
    fun `tag opens the tag picker with the selected text typed, and the chosen tag takes the selection's place`() =
        runViewModelTest(::viewModel) {
            val effects = collectEffects()

            putOnDisk(TASKS, TASKS_TEXT)

            open(TASKS)
            val flour = TASKS_TEXT.indexOf("flour")

            viewModel.buffer.edit {
                selection = TextRange(
                    flour,
                    flour + "flour".length
                )
            }

            viewModel.onIntent(EditorIntent.OnTagRequest)
            runCurrent()

            viewModel.buffer.edit { selection = TextRange(0) }

            viewModel.onIntent(
                EditorIntent.OnFormat(FormatAction.Tag("flour"))
            )

            runCurrent()

            assertEquals(
                EditorEffect.RequestTag(query = "flour") to
                    "- [ ] Buy #flour \n- [x] Soak beans\n",
                effects.first() to viewModel.buffer.text.toString()
            )
        }

    @Test
    fun `list keys edit the list at the cursor in edit mode`() = runViewModelTest(::viewModel) {
        putOnDisk(TASKS, TASKS_TEXT)

        open(TASKS)

        val cursor = TASKS_TEXT.indexOf('\n')
        val edit = ListEditing().edit(TASKS_TEXT, cursor, cursor, ListAction.NEW_ITEM)!!
        viewModel.onIntent(EditorIntent.OnListKey(edit))

        assertEquals(
            "- [ ] Buy flour\n- [ ] \n- [x] Soak beans\n",
            viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `a tag clicked in read mode asks to search it`() = runViewModelTest(::viewModel) {
        val effects = collectEffects()
        open(AREPAS)

        viewModel.onIntent(EditorIntent.OnTagClick("recipe/venezuelan"))
        runCurrent()

        assertEquals(
            listOf<EditorEffect>(EditorEffect.SearchTag("recipe/venezuelan")),
            effects
        )
    }

    @Test
    fun `a link clicked in read mode asks to open its note from the open one`() = runViewModelTest(::viewModel) {
        val effects = collectEffects()
        open(AREPAS)

        viewModel.onIntent(
            EditorIntent.OnLinkClick(
                ReadLink.Note("Welcome", LinkKind.WIKI)
            )
        )

        runCurrent()

        assertEquals(
            listOf<EditorEffect>(
                EditorEffect.OpenLink(AREPAS, "Welcome", LinkKind.WIKI)
            ),
            effects
        )
    }
}
