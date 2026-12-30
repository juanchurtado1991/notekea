package app.notekea.feature.editor.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.platform.KeepBeforeWindowClose
import app.notekea.core.designsystem.platform.LocalWindowCloseGuard
import app.notekea.core.designsystem.platform.WindowCloseGuard
import app.notekea.core.notes.domain.templates.DayNeighbors
import app.notekea.core.notes.domain.text.OutlineHeading
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.ui.shortcuts.WindowShortcut
import app.notekea.core.ui.window.requestFocusWhenLaidOut
import app.notekea.feature.editor.presentation.model.EditorEffect
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.outline.OutlineFocus
import app.notekea.feature.editor.presentation.view.EditorContent
import app.notekea.feature.editor.presentation.view.EditorPaneTools
import app.notekea.feature.editor.presentation.view.NoteFooter
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModel

private const val FOCUS_FRAMES = 5

@Composable
fun EditorScreen(
    notePath: RelativePath,
    viewModel: EditorViewModel,
    platformConventions: PlatformConventions,
    callbacks: EditorCallbacks,
    pane: EditorPaneTools,
    outlineFocus: OutlineFocus,
    onHeadingReveal: () -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    dayNeighbors: DayNeighbors? = null,
    isBookmarked: Boolean = false,
    footer: NoteFooter? = null
) {
    val state by viewModel.state.collectAsState()

    val textFocusRequester = remember { FocusRequester() }

    val onIntent: (EditorIntent) -> Unit = remember(viewModel) {
        viewModel::onIntent
    }

    // The half-typed title and properties are committed before their note gives way to another.
    val drafts = remember(viewModel) { WindowCloseGuard() }

    LaunchedEffect(notePath) {
        drafts.beforeClose()
        callbacks.onBeforeOpen(notePath)
        viewModel.onIntent(EditorIntent.OnOpen(notePath))
    }

    fun revealHeading(heading: OutlineHeading) {
        onHeadingReveal()
        pane.tracker.reveal(heading)
    }

    EditorEffects(
        viewModel,
        textFocusRequester,
        callbacks,
        { revealHeading(it) }
    )

    DisposableEffect(viewModel) {
        onDispose { viewModel.onIntent(EditorIntent.OnFlushRequest()) }
    }

    if (isActive) {
        EditorShortcuts(platformConventions, onIntent)
    }

    KeepBeforeWindowClose(drafts)

    CompositionLocalProvider(LocalWindowCloseGuard provides drafts) {
        EditorContent(
            state,
            viewModel.buffer,
            platformConventions,
            onIntent,
            modifier,
            textFocusRequester,
            pane.tracker,
            outlineFocus.takeIf { isActive },
            footer.takeIf { isActive },
            pane.foot,
            dayNeighbors,
            isBookmarked,
            pane.scrollMemory
        )
    }
}

@Composable
private fun EditorEffects(
    viewModel: EditorViewModel,
    textFocusRequester: FocusRequester,
    callbacks: EditorCallbacks,
    onRevealHeading: (OutlineHeading) -> Unit
) {
    val current by rememberUpdatedState(callbacks)
    val currentOnRevealHeading by rememberUpdatedState(onRevealHeading)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                EditorEffect.Closed -> current.onClosed()
                is EditorEffect.OpenLink -> current.onOpenLink(effect)
                is EditorEffect.OpenFile -> current.onOpenFile(effect.path)
                is EditorEffect.SearchTag -> current.onSearchTag(effect.tag)
                EditorEffect.RequestNoteLink -> current.onRequestNoteLink()
                is EditorEffect.RequestTag -> current.onRequestTag(effect.query)
                EditorEffect.RequestTemplate -> current.onRequestTemplate()
                EditorEffect.OpenPropertySettings -> current.onPropertySettings()
                is EditorEffect.ToggleBookmark -> current.onBookmarkToggle(effect.path)
                is EditorEffect.RevealFolder -> current.onRevealFolder(effect.path)
                EditorEffect.FocusText -> focusText(textFocusRequester)
                is EditorEffect.RevealHeading -> currentOnRevealHeading(effect.heading)
                is EditorEffect.DayStep -> current.onDayStep(effect.step)
            }
        }
    }
}

private suspend fun focusText(requester: FocusRequester) {
    requester.requestFocusWhenLaidOut(FOCUS_FRAMES)
}

@Composable
private fun EditorShortcuts(platformConventions: PlatformConventions, onIntent: (EditorIntent) -> Unit) {
    WindowShortcut(platformConventions.saveShortcut) {
        onIntent(EditorIntent.OnSaveShortcut)
    }

    WindowShortcut(platformConventions.findShortcut) {
        onIntent(EditorIntent.OnFindOpen)
    }

    WindowShortcut(platformConventions.toggleSourceShortcut) {
        onIntent(EditorIntent.OnSourceModeToggle)
    }

    WindowShortcut(platformConventions.toggleTaskShortcut) {
        onIntent(EditorIntent.OnTaskToggleShortcut)
    }
}
