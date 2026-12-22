package app.notekea.editor.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.OutlineHeading
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DayNeighbors
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.platform.KeepBeforeWindowClose
import app.notekea.core.presentation.platform.LocalWindowCloseGuard
import app.notekea.core.presentation.platform.WindowCloseGuard
import app.notekea.core.presentation.platform.WindowShortcut
import app.notekea.core.presentation.requestFocusWhenLaidOut
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.outline.OutlineFocus
import app.notekea.editor.presentation.view.EditorContent
import app.notekea.editor.presentation.view.EditorPaneTools
import app.notekea.editor.presentation.view.NoteFooter
import app.notekea.editor.presentation.viewmodel.EditorViewModel
import kotlinx.coroutines.CompletableDeferred

private const val FOCUS_FRAMES = 5
private const val PREVIEW_HEIGHT_DP = 420
private const val PREVIEW_WIDTH_DP = 720

/**
 * Editor entry point for [notePath] in one pane: saves the previous note first and saves before the window closes. Only
 * the active pane takes shortcuts; [onHeadingReveal] runs before an outline heading is scrolled to, so the window can
 * uncover the note.
 */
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

    // The title and properties half typed in the header, committed before their note gives way to another.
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

    KeepBeforeWindowClose {
        val isDraftKept = drafts.beforeClose()
        val flushed = CompletableDeferred<Boolean>()
        viewModel.onIntent(EditorIntent.OnFlushRequest(flushed))
        flushed.await() && isDraftKept
    }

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
                is EditorEffect.Renamed -> current.onRenamed(effect)
                is EditorEffect.SearchTag -> current.onSearchTag(effect.tag)
                EditorEffect.RequestNoteLink -> current.onRequestNoteLink()
                is EditorEffect.RequestTag -> current.onRequestTag(effect.query)
                EditorEffect.RequestTemplate -> current.onRequestTemplate()
                EditorEffect.OpenPropertySettings -> current.onPropertySettings()
                is EditorEffect.ToggleBookmark -> current.onBookmarkToggle(effect.path)
                is EditorEffect.RevealFolder -> current.onRevealFolder(effect.path)
                is EditorEffect.UnsavedKept -> current.onUnsavedKept(effect)
                EditorEffect.FocusText -> focusText(textFocusRequester)
                is EditorEffect.RevealHeading -> currentOnRevealHeading(effect.heading)
                is EditorEffect.DayStep -> current.onDayStep(effect.step)
            }
        }
    }
}

/** Gives the keyboard to the note's text once the field that replaced the loading skeleton is laid out. */
private suspend fun focusText(requester: FocusRequester) {
    requester.requestFocusWhenLaidOut(FOCUS_FRAMES)
}

/** Save, Find in note, Source and toggling a task work whatever has focus while the editor's pane is active. */
@Composable
private fun EditorShortcuts(
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
) {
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

@Preview
@Composable
private fun EditorScreenPreview() {
    NotekeaPreviewThemes {
        Box(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) {
            EditorContent(
                EditorPreviewData.state(),
                EditorPreviewData.buffer(),
                EditorPreviewData.platformConventions,
                {}
            )
        }
    }
}
