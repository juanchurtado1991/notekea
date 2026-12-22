package app.notekea.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.core.presentation.effectsOf
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorVaultEffect
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlin.test.BeforeTest

/**
 * The editor over real use cases and fake ports. The open note is polled forever, so time only moves with
 * [advanceTimeBy] and [runCurrent], never `advanceUntilIdle`, and every test ends by cancelling the ViewModel's scope.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class EditorViewModelTestBase : ViewModelTestBase() {
    protected val fixture = EditorViewModels(testDispatcher)
    protected val scanner = fixture.scanner
    protected val store = fixture.store
    protected val operations = fixture.operations
    protected val viewModel by lazy { fixture.create() }

    @BeforeTest
    fun setUp() {
        // Like the real store, which switches to the IO dispatcher: a save that cancels itself is stopped there.
        store.suspendsLikeDisk = true
        putOnDisk(AREPAS, AREPAS_TEXT)
        putOnDisk(WELCOME, "# Welcome\n")
    }

    protected fun TestScope.open(path: RelativePath) {
        viewModel.onIntent(EditorIntent.OnOpen(path))
        runCurrent()
    }

    /** Types into the text field: replaces the body and lets the ViewModel see the change. */
    protected fun TestScope.type(text: String) {
        viewModel.buffer.edit { replace(0, length, text) }
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    protected fun TestScope.changeOutside(text: String) {
        store.texts[AREPAS] = text

        scanner.addNote(
            file(AREPAS.value, 1L)
        )

        advanceTimeBy(TWO_SECONDS_MILLIS)
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    protected fun TestScope.deleteOutside() {
        store.texts.remove(AREPAS)
        scanner.files.remove(AREPAS)
        advanceTimeBy(TWO_SECONDS_MILLIS)
    }

    protected fun TestScope.autosave() {
        advanceTimeBy(SECOND_MILLIS + 1)
        runCurrent()
    }

    protected fun TestScope.collectEffects(): List<EditorEffect> {
        val effects = effectsOf(viewModel)
        return effects
    }

    protected fun TestScope.collectVaultEffects(): List<EditorVaultEffect> {
        val effects = mutableListOf<EditorVaultEffect>()
        backgroundScope.launch { viewModel.vaultEffects.collect { effects += it } }
        runCurrent()
        return effects
    }

    protected fun TestScope.commitTitle(name: String) {
        viewModel.onIntent(EditorIntent.OnTitleCommit(name, viewModel.state.value.visit))
        runCurrent()
    }

    protected fun putOnDisk(path: RelativePath, text: String) {
        fixture.putOnDisk(path, text)
    }

    companion object {
        const val TASKS_TEXT = "- [ ] Buy flour\n- [x] Soak beans\n"
        const val AREPAS_TEXT = "---\ntags: [recipe]\n---\n# Arepas\n"
        const val HALF_SECOND_MILLIS = 500L
        const val SECOND_MILLIS = 1_000L
        const val TWO_SECONDS_MILLIS = 2_000L
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val TASKS = RelativePath("Tasks.md")
        val WELCOME = RelativePath("Welcome.md")
    }
}
