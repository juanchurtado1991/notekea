package app.notekea.editor.presentation.properties

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.preferences.domain.CustomProperty
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.editor.presentation.viewmodel.EditorViewModels
import app.notekea.editor.presentation.viewmodel.sendAndSettle
import app.notekea.editor.presentation.viewmodel.settleEditor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The properties above a note, edited over real use cases and fakes: saved at once, line by line. */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorPropertiesTest : ViewModelTestBase() {
    private val fixture = EditorViewModels(testDispatcher)
    private val viewModel by lazy { fixture.create() }

    @BeforeTest
    fun setUp() {
        fixture.putOnDisk(NOTE, TEXT)
    }

    @Test
    fun `each edit rewrites only its property's lines at once, keeping the text and the rest`() =
        runViewModelTest(::viewModel) {
            open()
            val opened = viewModel.state.value.properties

            send(
                PropertyIntent.OnValueChange(
                    "status",
                    PropertyValue.Text("Tested")
                )
            )

            send(
                PropertyIntent.OnAddCustom(
                    CustomProperty("property", PropertyType.NUMBER)
                )
            )

            send(
                PropertyIntent.OnRename("property", "favorite")
            )

            send(PropertyIntent.OnRemove("servings"))

            assertEquals(
                listOf(
                    "status" to PropertyValue.Text("draft"),
                    "status" to PropertyValue.Text("Tested"),
                    "favorite" to PropertyValue.Number("0")
                ) to "---\n# kept\nstatus: Tested\ntags: [recipe]\nfavorite: 0\n---\n# Arepas\n",
                listOf(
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
        runViewModelTest(::viewModel) {
            open()

            send(
                PropertyIntent.OnRename("status", "tags")
            )

            send(
                PropertyIntent.OnRename("status", "bad: name")
            )

            val unchanged = fixture.store.texts[NOTE]

            send(
                PropertyIntent.OnSourceEdit(
                    NOTE,
                    "title: Arepas\nstatus: done"
                )
            )

            assertEquals(
                TEXT to "---\ntitle: Arepas\nstatus: done\n---\n# Arepas\n",
                unchanged to fixture.store.texts[NOTE]
            )
        }

    // The fixed YAML cannot wait for the source to be left: a click on Preview's text never leaves it.
    @Test
    fun `YAML typed in the source is saved once typing pauses, so a fix shows at once`() =
        runViewModelTest(::viewModel) {
            fixture.store.texts[NOTE] = BROKEN
            open()
            val broken = viewModel.state.value.properties

            viewModel.onIntent(
                PropertyIntent.OnSourceEdit(NOTE, "title: Broken")
            )

            advanceTimeBy(TYPING_MILLIS)
            runCurrent()
            val whileTyping = fixture.store.texts[NOTE]

            send(
                PropertyIntent.OnSourceEdit(NOTE, FIXED)
            )

            assertEquals(
                listOf(FrontmatterContent.Invalid(2), BROKEN, listOf("title")),
                listOf(broken, whileTyping, properties().map { it.key })
            )
        }

    @Test
    fun `a pending source edit is saved before another note opens, and never into it`() =
        runViewModelTest(::viewModel) {
            fixture.store.texts[NOTE] = BROKEN
            fixture.putOnDisk(OTHER, TEXT)
            open()

            viewModel.onIntent(
                PropertyIntent.OnSourceEdit(NOTE, FIXED)
            )

            send(EditorIntent.OnOpen(OTHER))

            send(
                PropertyIntent.OnSourceEdit(NOTE, "status: lost")
            )

            assertEquals(
                "---\n$FIXED\n---\n# Broken\n" to TEXT,
                fixture.store.texts[NOTE] to fixture.store.texts[OTHER]
            )
        }

    @Test
    fun `YAML whose write failed is kept with the text when the note is left`() = runViewModelTest(::viewModel) {
        fixture.store.texts[NOTE] = BROKEN
        fixture.store.texts[OTHER] = TEXT
        fixture.operations.existing += OTHER
        open()
        fixture.store.refused += NOTE

        send(
            PropertyIntent.OnSourceEdit(NOTE, FIXED)
        )

        send(EditorIntent.OnOpen(OTHER))

        assertEquals(
            "---\n$FIXED\n---\n# Broken\n",
            fixture.store.texts[COPY]
        )
    }

    @Test
    fun `YAML that met an outside change is written by Keep mine, and dropped by Load theirs`() =
        runViewModelTest(::viewModel) {
            val mine = "---\n$FIXED\n---\n# Broken\n"

            val answers = listOf(
                EditorIntent.OnKeepMine to mine,
                EditorIntent.OnLoadTheirs to OUTSIDE
            )

            answers.forEach { (answer, expected) ->
                fixture.store.texts[NOTE] = BROKEN
                send(EditorIntent.OnOpen(null))
                open()

                viewModel.onIntent(
                    PropertyIntent.OnSourceEdit(NOTE, FIXED)
                )

                fixture.store.texts[NOTE] = OUTSIDE
                advanceTimeBy(SETTLE_MILLIS)
                runCurrent()

                send(answer)
                send(EditorIntent.OnSaveShortcut)

                assertEquals(
                    expected,
                    fixture.store.texts[NOTE]
                )
            }
        }

    @Test
    fun `YAML shown while a conflict waits is written by Keep mine, though the source lost the focus`() =
        runViewModelTest(::viewModel) {
            open()
            fixture.store.texts[NOTE] = OUTSIDE
            send(PropertyIntent.OnSourceEdit(NOTE, "title: One"))
            send(PropertyIntent.OnSourceEdit(NOTE, FIXED))
            send(EditorIntent.OnFocusLost)
            val shown = viewModel.state.value.propertiesSource

            send(EditorIntent.OnKeepMine)

            assertEquals(
                FIXED to "---\n$FIXED\n---\n# Arepas\n",
                shown to fixture.store.texts[NOTE]
            )
        }

    // The form's edit was dropped, untold, while YAML typed in the source waited for the answer.
    @Test
    fun `an edit of the form made while a conflict waits, or that meets it, is shown and written by Keep mine`() =
        runViewModelTest(::viewModel) {
            open()
            fixture.store.texts[NOTE] = OUTSIDE
            send(PropertyIntent.OnValueChange("status", PropertyValue.Text("done")))
            send(PropertyIntent.OnRemove("servings"))
            val shown = properties().map { it.key to it.value }.first()
            val outside = fixture.store.texts[NOTE]

            send(EditorIntent.OnKeepMine)

            assertEquals(
                Triple(
                    "status" to PropertyValue.Text("done"),
                    OUTSIDE,
                    "---\n# kept\nstatus: done\ntags: [recipe]\n---\n# Arepas\n"
                ),
                Triple(shown, outside, fixture.store.texts[NOTE])
            )
        }

    @Test
    fun `an edit of the form that met an outside change is dropped by Load theirs`() = runViewModelTest(::viewModel) {
        open()
        fixture.store.texts[NOTE] = OUTSIDE
        send(PropertyIntent.OnRemove("servings"))

        send(EditorIntent.OnLoadTheirs)
        send(EditorIntent.OnSaveShortcut)

        assertEquals(
            OUTSIDE to listOf("title"),
            fixture.store.texts[NOTE] to properties().map { it.key }
        )
    }

    @Test
    fun `YAML typed while the one before is written is saved too`() = runViewModelTest(::viewModel) {
        open()
        val slowDisk = CompletableDeferred<Unit>()
        fixture.store.readGate = slowDisk
        viewModel.onIntent(PropertyIntent.OnSourceEdit(NOTE, "title: One"))
        viewModel.onIntent(EditorIntent.OnSaveShortcut)
        runCurrent()

        viewModel.onIntent(PropertyIntent.OnSourceEdit(NOTE, "title: Two"))
        fixture.store.readGate = null
        slowDisk.complete(Unit)
        runCurrent()
        viewModel.onIntent(EditorIntent.OnSaveShortcut)
        runCurrent()

        assertEquals(
            "---\ntitle: Two\n---\n# Arepas\n",
            fixture.store.texts[NOTE]
        )
    }

    @Test
    fun `an edit of the form right after typing YAML keeps both`() = runViewModelTest(::viewModel) {
        open()
        viewModel.onIntent(PropertyIntent.OnSourceEdit(NOTE, "title: One\nservings: 4"))

        send(PropertyIntent.OnRemove("servings"))

        assertEquals(
            "---\ntitle: One\n---\n# Arepas\n",
            fixture.store.texts[NOTE]
        )
    }

    @Test
    fun `the source view is toggled`() = runViewModelTest(::viewModel) {
        open()
        send(PropertyIntent.OnSourceToggle)
        assertEquals(true, viewModel.state.value.isSourceShown)
    }

    @Test
    fun `a known property is added under its name once, and a status typed joins the statuses`() =
        runViewModelTest(::viewModel) {
            open()
            send(PropertyIntent.OnAddKnown(KnownProperty.DUE))
            send(PropertyIntent.OnAddKnown(KnownProperty.DUE))
            send(PropertyIntent.OnAddKnown(KnownProperty.STATUS))
            send(PropertyIntent.OnStatusAdd("status", " Blocked "))

            assertEquals(
                listOf(
                    "---\n# kept\nstatus: Blocked\ntags: [recipe]\nservings: 4\ndue: 2026-10-26\n---\n# Arepas\n",
                    listOf("TODO", "IN PROGRESS", "DONE", "Blocked")
                ),
                listOf(fixture.store.texts[NOTE], viewModel.state.value.propertyPreferences.statuses)
            )
        }

    @Test
    fun `the window closing waits for a status typed to join the statuses`() = runViewModelTest(::viewModel) {
        open()
        fixture.propertyPreferences.gate.close()
        send(PropertyIntent.OnStatusAdd("status", "Blocked"))
        val done = CompletableDeferred<Boolean>()

        send(EditorIntent.OnFlushRequest(done))
        val isDoneBefore = done.isCompleted
        fixture.propertyPreferences.gate.open()
        settleEditor()

        assertEquals(false to true, isDoneBefore to done.isCompleted)
    }

    // The code review of 2026-12-21: opening a note started the editor's state anew, and the statuses and custom
    // properties of Settings, read once, were lost until Settings changed them again.
    @Test
    fun `the statuses and custom properties of Settings stay when another note opens`() =
        runViewModelTest(::viewModel) {
            val chosen = PropertyPreferences(
                statuses = listOf("Idea", "Cooked"),
                custom = listOf(CustomProperty("rating", PropertyType.NUMBER))
            )

            fixture.propertyPreferences.kept.value = chosen
            fixture.putOnDisk(OTHER, TEXT)
            open()
            send(EditorIntent.OnOpen(OTHER))

            assertEquals(chosen, viewModel.state.value.propertyPreferences)
        }

    @Test
    fun `a property is not added, nor another renamed to it, beside the one the note reads it from`() =
        runViewModelTest(::viewModel) {
            fixture.putOnDisk(NOTE, "---\ntag: recipe\nStatus: draft\n---\n# Arepas\n")
            open()
            send(PropertyIntent.OnAddKnown(KnownProperty.TAGS))
            send(PropertyIntent.OnAddCustom(CustomProperty("status", PropertyType.TEXT)))
            send(PropertyIntent.OnRename("Status", "tags"))
            send(PropertyIntent.OnRename("Status", "status"))

            assertEquals("---\ntag: recipe\nstatus: draft\n---\n# Arepas\n", fixture.store.texts[NOTE])
        }

    private fun properties() = (viewModel.state.value.properties as FrontmatterContent.Properties).properties

    private fun TestScope.open() {
        send(EditorIntent.OnOpen(NOTE))
    }

    private fun TestScope.send(intent: EditorIntent) = sendAndSettle(viewModel, intent, SETTLE_MILLIS)

    companion object {
        private const val FIXED = "title: Broken on purpose"
        private const val OUTSIDE = "---\ntitle: Broken\n---\n# Broken\n"
        private const val SETTLE_MILLIS = 1_200L
        private const val TYPING_MILLIS = 500L
        private val OTHER = RelativePath("Recipes/Cachapas.md")
        private const val BROKEN = "---\ntitle: Broken on purpose\nthis line is not a property\n---\n# Broken\n"
        private const val TEXT = "---\n# kept\nstatus: draft\ntags: [recipe]\nservings: 4\n---\n# Arepas\n"
        private val NOTE = RelativePath("Recipes/Arepas.md")
        private val COPY = RelativePath("Recipes/Arepas (unsaved).md")
    }
}
