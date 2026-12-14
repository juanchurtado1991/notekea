package app.notekea.editor.presentation.properties

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.viewModelScope
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.editor.presentation.viewmodel.EditorViewModels
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The properties above a note, edited over real use cases and fakes: saved at once, line by line. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorPropertiesTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(dispatcher = testDispatcher)
    private val viewModel by lazy { fixture.create() }

    @BeforeTest
    fun setUp() {
        fixture.store.texts[NOTE] = TEXT
        fixture.scanner.addNote(file = file(path = NOTE.value))
        fixture.operations.existing += NOTE
    }

    @Test
    fun `each edit rewrites only its property's lines at once, keeping the text and the rest`() =
        runPropertiesTest {
            open()
            val opened = viewModel.state.value.properties

            send(
                intent = PropertyIntent.OnValueChange(
                    key = "status",
                    value = PropertyValue.Text(text = "Tested")
                )
            )

            send(
                intent = PropertyIntent.OnAddCustom(
                    property = CustomProperty(name = "property", type = PropertyType.NUMBER)
                )
            )

            send(
                intent = PropertyIntent.OnRename(from = "property", to = "favorite")
            )

            send(intent = PropertyIntent.OnRemove(key = "servings"))

            assertEquals(
                expected = listOf(
                    "status" to PropertyValue.Text(text = "draft"),
                    "status" to PropertyValue.Text(text = "Tested"),
                    "favorite" to PropertyValue.Number(text = "0")
                ) to "---\n# kept\nstatus: Tested\ntags: [recipe]\nfavorite: 0\n---\n# Arepas\n",
                actual = listOf(
                    (opened as FrontmatterContent.Properties).properties.first().let {
                        it.key to it.value
                    },
                    properties().first().let {
                        it.key to it.value
                    },
                    properties().last().let {
                        it.key to it.value
                    }
                ) to fixture.store.texts[NOTE]
            )
        }

    @Test
    fun `a taken or invalid name is not written, and the source replaces the frontmatter`() =
        runPropertiesTest {
            open()

            send(
                intent = PropertyIntent.OnRename(from = "status", to = "tags")
            )

            send(
                intent = PropertyIntent.OnRename(from = "status", to = "bad: name")
            )

            val unchanged = fixture.store.texts[NOTE]

            send(
                intent = PropertyIntent.OnSourceCommit(
                    path = NOTE,
                    yaml = "title: Arepas\nstatus: done"
                )
            )

            assertEquals(
                expected = TEXT to "---\ntitle: Arepas\nstatus: done\n---\n# Arepas\n",
                actual = unchanged to fixture.store.texts[NOTE]
            )
        }

    // The fixed YAML cannot wait for the source to be left: a click on Preview's text never leaves it.
    @Test
    fun `YAML typed in the source is saved once typing pauses, so a fix shows at once`() =
        runPropertiesTest {
            fixture.store.texts[NOTE] = BROKEN
            open()
            val broken = viewModel.state.value.properties

            viewModel.onIntent(
                intent = PropertyIntent.OnSourceEdit(path = NOTE, yaml = "title: Broken")
            )

            advanceTimeBy(delayTimeMillis = TYPING_MILLIS)
            runCurrent()
            val whileTyping = fixture.store.texts[NOTE]

            send(
                intent = PropertyIntent.OnSourceEdit(path = NOTE, yaml = FIXED)
            )

            assertEquals(
                expected = listOf(FrontmatterContent.Invalid(line = 2), BROKEN, listOf("title")),
                actual = listOf(broken, whileTyping, properties().map { it.key })
            )
        }

    @Test
    fun `a pending source edit is saved before another note opens, and never into it`() =
        runPropertiesTest {
            fixture.store.texts[NOTE] = BROKEN
            fixture.store.texts[OTHER] = TEXT
            fixture.scanner.addNote(file = file(path = OTHER.value))
            fixture.operations.existing += OTHER
            open()

            viewModel.onIntent(
                intent = PropertyIntent.OnSourceEdit(path = NOTE, yaml = FIXED)
            )

            send(intent = EditorIntent.OnOpen(path = OTHER))

            send(
                intent = PropertyIntent.OnSourceCommit(path = NOTE, yaml = "status: lost")
            )

            assertEquals(
                expected = "---\n$FIXED\n---\n# Broken\n" to TEXT,
                actual = fixture.store.texts[NOTE] to fixture.store.texts[OTHER]
            )
        }

    @Test
    fun `YAML whose write failed is kept with the text when the note is left`() =
        runPropertiesTest {
            fixture.store.texts[NOTE] = BROKEN
            fixture.store.texts[OTHER] = TEXT
            fixture.operations.existing += OTHER
            open()
            fixture.store.refused += NOTE

            send(
                intent = PropertyIntent.OnSourceEdit(path = NOTE, yaml = FIXED)
            )

            send(intent = EditorIntent.OnOpen(path = OTHER))

            assertEquals(
                expected = "---\n$FIXED\n---\n# Broken\n",
                actual = fixture.store.texts[COPY]
            )
        }

    @Test
    fun `YAML that met an outside change is written by Keep mine, and dropped by Load theirs`() =
        runPropertiesTest {
            val mine = "---\n$FIXED\n---\n# Broken\n"

            val answers = listOf(
                EditorIntent.OnKeepMine to mine,
                EditorIntent.OnLoadTheirs to OUTSIDE
            )

            answers.forEach { (answer, expected) ->
                fixture.store.texts[NOTE] = BROKEN
                send(intent = EditorIntent.OnOpen(path = null))
                open()

                viewModel.onIntent(
                    intent = PropertyIntent.OnSourceEdit(path = NOTE, yaml = FIXED)
                )

                fixture.store.texts[NOTE] = OUTSIDE
                advanceTimeBy(delayTimeMillis = SETTLE_MILLIS)
                runCurrent()

                send(intent = answer)
                send(intent = EditorIntent.OnSaveShortcut)

                assertEquals(
                    expected = expected,
                    actual = fixture.store.texts[NOTE]
                )
            }
        }

    @Test
    fun `the fold is remembered for every note and run, and the source view is toggled`() =
        runPropertiesTest {
            open()
            send(intent = PropertyIntent.OnFoldToggle)
            send(intent = PropertyIntent.OnSourceToggle)

            assertEquals(
                expected = Triple(false, true, false),
                actual = Triple(
                    viewModel.state.value.isPropertiesExpanded,
                    viewModel.state.value.isSourceShown,
                    fixture.preferences.isPropertiesExpanded
                )
            )
        }

    @Test
    fun `a known property is added under its name once, and a status typed joins the statuses`() =
        runPropertiesTest {
            open()
            send(intent = PropertyIntent.OnAddKnown(property = KnownProperty.DUE))
            send(intent = PropertyIntent.OnAddKnown(property = KnownProperty.DUE))
            send(intent = PropertyIntent.OnAddKnown(property = KnownProperty.STATUS))
            send(intent = PropertyIntent.OnStatusAdd(key = "status", status = " Blocked "))

            assertEquals(
                expected = listOf(
                    "---\n# kept\nstatus: Blocked\ntags: [recipe]\nservings: 4\ndue: 2026-10-26\n---\n# Arepas\n",
                    listOf("TODO", "IN PROGRESS", "DONE", "Blocked")
                ),
                actual = listOf(fixture.store.texts[NOTE], viewModel.state.value.statuses)
            )
        }

    private fun properties() =
        (viewModel.state.value.properties as FrontmatterContent.Properties).properties

    private fun TestScope.open() {
        send(intent = EditorIntent.OnOpen(path = NOTE))
    }

    private fun TestScope.send(intent: EditorIntent) {
        viewModel.onIntent(intent = intent)
        runCurrent()
        Snapshot.sendApplyNotifications()
        advanceTimeBy(delayTimeMillis = SETTLE_MILLIS)
        runCurrent()
    }

    private fun runPropertiesTest(body: suspend TestScope.() -> Unit) = runTest(
        context = testDispatcher
    ) {
        try {
            body()
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    companion object {
        private const val FIXED = "title: Broken on purpose"
        private const val OUTSIDE = "---\ntitle: Broken\n---\n# Broken\n"
        private const val SETTLE_MILLIS = 1_200L
        private const val TYPING_MILLIS = 500L
        private val OTHER = RelativePath(value = "Recipes/Cachapas.md")
        private const val BROKEN =
            "---\ntitle: Broken on purpose\nthis line is not a property\n---\n# Broken\n"
        private const val TEXT =
            "---\n# kept\nstatus: draft\ntags: [recipe]\nservings: 4\n---\n# Arepas\n"
        private val NOTE = RelativePath(value = "Recipes/Arepas.md")
        private val COPY = RelativePath(value = "Recipes/Arepas (unsaved).md")
    }
}
