package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.runtime.snapshots.Snapshot
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.file
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.core.ui.mvi.effectsOf
import app.notekea.feature.editor.presentation.model.EditorEffect
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.EditorVaultEffect
import kotlin.test.BeforeTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent

/**
 * The open note is polled forever: move time with advanceTimeBy, never advanceUntilIdle, and cancel the ViewModel's
 * scope.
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

    protected fun TestScope.type(text: String) {
        viewModel.buffer.edit { replace(0, length, text) }
        Snapshot.sendApplyNotifications()
        runCurrent()
    }

    protected fun TestScope.changeOutside(text: String, modifiedAt: Long = 1L) {
        store.texts[AREPAS] = text

        scanner.addNote(file(AREPAS.value, modifiedAt))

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
