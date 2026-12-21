package app.notekea.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.text.TextRange
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.ListAction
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
        runEditorTest {
            open(path = AREPAS)
            type(text = "Arepas, arepas and more AREPAS")

            viewModel.onIntent(intent = EditorIntent.OnFindOpen)
            viewModel.onIntent(intent = EditorIntent.OnFindQueryChange(query = "arepas"))
            val first = viewModel.state.value.find
            viewModel.onIntent(intent = EditorIntent.OnFindPrevious)
            val wrapped = viewModel.state.value.find?.current
            viewModel.onIntent(intent = EditorIntent.OnFindNext)

            assertEquals(
                expected = FindState(
                    query = "arepas",
                    matches = listOf(0..5, 8..13, 24..29),
                    current = 0
                ),
                actual = first
            )

            assertEquals(
                expected = 2 to 0,
                actual = wrapped to viewModel.state.value.find?.current
            )
        }

    @Test
    fun `closing find leaves the current match selected, and edits keep the matches up to date`() =
        runEditorTest {
            open(path = AREPAS)
            type(text = "one two one")
            viewModel.onIntent(intent = EditorIntent.OnFindOpen)
            viewModel.onIntent(intent = EditorIntent.OnFindQueryChange(query = "one"))
            viewModel.onIntent(intent = EditorIntent.OnFindNext)

            type(text = "one two one one")
            val afterEdit = viewModel.state.value.find
            viewModel.onIntent(intent = EditorIntent.OnFindClose)

            assertEquals(
                expected = FindState(
                    query = "one",
                    matches = listOf(0..2, 8..10, 12..14),
                    current = 1
                ),
                actual = afterEdit
            )

            assertEquals(
                expected = null to TextRange(start = 8, end = 11),
                actual = viewModel.state.value.find to viewModel.buffer.selection
            )
        }

    // The code review of 2026-12-11: kept by its index, the current match became an earlier one.
    @Test
    fun `text typed above the current match keeps that match current`() = runEditorTest {
        open(path = AREPAS)
        type(text = "foo bar foo baz foo")
        viewModel.onIntent(intent = EditorIntent.OnFindOpen)
        viewModel.onIntent(intent = EditorIntent.OnFindQueryChange(query = "foo"))
        viewModel.onIntent(intent = EditorIntent.OnFindNext)
        viewModel.onIntent(intent = EditorIntent.OnFindNext)

        type(text = "foo foo bar foo baz foo")

        assertEquals(
            expected = 20..22,
            actual = viewModel.state.value.find?.run {
                current?.let {
                    matches[it]
                }
            }
        )
    }

    @Test
    fun `a query that is not in the note has no current match`() = runEditorTest {
        open(path = AREPAS)

        viewModel.onIntent(intent = EditorIntent.OnFindOpen)
        viewModel.onIntent(intent = EditorIntent.OnFindQueryChange(query = "pizza"))
        viewModel.onIntent(intent = EditorIntent.OnFindNext)

        assertEquals(
            expected = FindState(query = "pizza", matches = emptyList(), current = null),
            actual = viewModel.state.value.find
        )
    }

    @Test
    fun `clicking a task checks it in the text, which is saved like any edit`() = runEditorTest {
        putOnDisk(path = TASKS, text = TASKS_TEXT)

        open(path = TASKS)

        val flour = viewModel.buffer.text.indexOf(string = "[ ] Buy flour") + 1

        viewModel.onIntent(intent = EditorIntent.OnTaskToggle(stateIndex = flour))
        Snapshot.sendApplyNotifications()
        advanceTimeBy(delayTimeMillis = TWO_SECONDS_MILLIS)
        runCurrent()

        assertEquals(
            expected = "- [x] Buy flour\n- [x] Soak beans\n",
            actual = store.texts.getValue(TASKS)
        )
    }

    @Test
    fun `mod+enter toggles the task on the cursor line`() = runEditorTest {
        putOnDisk(path = TASKS, text = TASKS_TEXT)

        open(path = TASKS)

        viewModel.buffer.edit { selection = TextRange(index = length - 2) }

        viewModel.onIntent(intent = EditorIntent.OnTaskToggleShortcut)

        assertEquals(
            expected = "- [ ] Buy flour\n- [ ] Soak beans\n",
            actual = viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `a click on what is no longer a task changes nothing`() = runEditorTest {
        putOnDisk(path = TASKS, text = TASKS_TEXT)

        open(path = TASKS)

        viewModel.onIntent(intent = EditorIntent.OnTaskToggle(stateIndex = 0))
        viewModel.onIntent(intent = EditorIntent.OnTaskToggle(stateIndex = TASKS_TEXT.length + 5))

        assertEquals(
            expected = TASKS_TEXT,
            actual = viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `a click on a space or an x that is no task's box, or on a task in code, changes nothing`() =
        runEditorTest {
            val text = "- [ ] Buy flour\n```\n- [ ] Not a task\n```\nfix\n"
            putOnDisk(path = TASKS, text = text)

            open(path = TASKS)

            listOf(" flour", "[ ] Not", "x\n").forEach {
                val index = text.indexOf(string = it) + if (it.startsWith(prefix = "[")) 1 else 0
                viewModel.onIntent(intent = EditorIntent.OnTaskToggle(stateIndex = index))
            }

            assertEquals(
                expected = text,
                actual = viewModel.buffer.text.toString()
            )
        }

    @Test
    fun `a toolbar action formats the selection as one edit, saved like typing, and gives the text the keyboard`() =
        runEditorTest {
            val effects = collectEffects()

            putOnDisk(path = TASKS, text = TASKS_TEXT)

            open(path = TASKS)
            val flour = TASKS_TEXT.indexOf(string = "flour")

            viewModel.buffer.edit {
                selection = TextRange(
                    start = flour,
                    end = flour + "flour".length
                )
            }

            viewModel.onIntent(
                intent = EditorIntent.OnFormat(
                    action = FormatAction.Bold(placeholder = "bold text")
                )
            )

            runCurrent()
            val selected = viewModel.buffer.selection
            Snapshot.sendApplyNotifications()
            advanceTimeBy(delayTimeMillis = TWO_SECONDS_MILLIS)
            runCurrent()

            assertEquals(
                expected = Triple(
                    "- [ ] Buy **flour**\n- [x] Soak beans\n",
                    TextRange(
                        start = flour + 2,
                        end = flour + 2 + "flour".length
                    ),
                    listOf<EditorEffect>(EditorEffect.FocusText)
                ),
                actual = Triple(store.texts.getValue(TASKS), selected, effects.toList())
            )
        }

    @Test
    fun `the selection is kept while the quick switcher picks a note, which links it, or comes back on closing`() =
        runEditorTest {
            putOnDisk(path = TASKS, text = TASKS_TEXT)

            open(path = TASKS)
            val flour = TASKS_TEXT.indexOf(string = "flour")

            val select = {
                viewModel.buffer.edit {
                    selection = TextRange(
                        start = flour,
                        end = flour + "flour".length
                    )
                }
            }

            // The palette takes the keyboard, and the text field drops its selection.
            val pickerTakesFocus = {
                viewModel.buffer.edit { selection = TextRange(index = 0) }
            }

            select()
            viewModel.onIntent(intent = EditorIntent.OnNoteLinkRequest)
            pickerTakesFocus()
            viewModel.onIntent(intent = EditorIntent.OnPickerDismissed)
            val restored = viewModel.buffer.selection
            viewModel.onIntent(intent = EditorIntent.OnNoteLinkRequest)
            pickerTakesFocus()

            val link = FormatAction.NoteLink(
                target = "Flour",
                path = RelativePath(value = "Flour.md"),
                source = viewModel.state.value.notePath
            )

            viewModel.onIntent(intent = EditorIntent.OnNotePicked(link = link))

            assertEquals(
                expected = TextRange(
                    start = flour,
                    end = flour + "flour".length
                ) to
                    "- [ ] Buy [[Flour|flour]]\n- [x] Soak beans\n",
                actual = restored to viewModel.buffer.text.toString()
            )
        }

    @Test
    fun `tag opens the tag picker with the selected text typed, and the chosen tag takes the selection's place`() =
        runEditorTest {
            val effects = collectEffects()

            putOnDisk(path = TASKS, text = TASKS_TEXT)

            open(path = TASKS)
            val flour = TASKS_TEXT.indexOf(string = "flour")

            viewModel.buffer.edit {
                selection = TextRange(
                    start = flour,
                    end = flour + "flour".length
                )
            }

            viewModel.onIntent(intent = EditorIntent.OnTagRequest)
            runCurrent()

            viewModel.buffer.edit { selection = TextRange(index = 0) }

            viewModel.onIntent(
                intent = EditorIntent.OnFormat(action = FormatAction.Tag(name = "flour"))
            )

            runCurrent()

            assertEquals(
                expected =
                EditorEffect.RequestTag(query = "flour") to
                    "- [ ] Buy #flour \n- [x] Soak beans\n",
                actual = effects.first() to viewModel.buffer.text.toString()
            )
        }

    @Test
    fun `list keys edit the list at the cursor in edit mode`() = runEditorTest {
        putOnDisk(path = TASKS, text = TASKS_TEXT)

        open(path = TASKS)

        viewModel.buffer.edit { selection = TextRange(index = TASKS_TEXT.indexOf(char = '\n')) }

        viewModel.onIntent(intent = EditorIntent.OnListKey(action = ListAction.NEW_ITEM))

        assertEquals(
            expected = "- [ ] Buy flour\n- [ ] \n- [x] Soak beans\n",
            actual = viewModel.buffer.text.toString()
        )
    }

    @Test
    fun `a tag clicked in read mode asks to search it`() = runEditorTest {
        val effects = collectEffects()
        open(path = AREPAS)

        viewModel.onIntent(intent = EditorIntent.OnTagClick(tag = "recipe/venezuelan"))
        runCurrent()

        assertEquals(
            expected = listOf<EditorEffect>(EditorEffect.SearchTag(tag = "recipe/venezuelan")),
            actual = effects
        )
    }

    @Test
    fun `a link clicked in read mode asks to open its note from the open one`() = runEditorTest {
        val effects = collectEffects()
        open(path = AREPAS)

        viewModel.onIntent(
            intent = EditorIntent.OnLinkClick(
                link = ReadLink.Note(target = "Welcome", kind = LinkKind.WIKI)
            )
        )

        runCurrent()

        assertEquals(
            expected = listOf<EditorEffect>(
                EditorEffect.OpenLink(source = AREPAS, target = "Welcome", kind = LinkKind.WIKI)
            ),
            actual = effects
        )
    }
}
