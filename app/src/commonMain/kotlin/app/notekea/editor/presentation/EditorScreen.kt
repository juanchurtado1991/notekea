package app.notekea.editor.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.OutlineHeading
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DayNeighbors
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.platform.BeforeWindowClose
import app.notekea.core.presentation.platform.WindowShortcut
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.sidepanel.SidePanelHost
import app.notekea.editor.presentation.view.EditorContent
import app.notekea.editor.presentation.view.NoteFooter
import app.notekea.editor.presentation.view.EditorPaneTools
import app.notekea.editor.presentation.viewmodel.EditorCallbacks
import app.notekea.editor.presentation.viewmodel.EditorViewModel
import kotlinx.coroutines.channels.Channel

private const val PREVIEW_HEIGHT_DP = 420
private const val PREVIEW_WIDTH_DP = 720

/**
 * Editor entry point for [notePath] in one pane: opens it (saving the previous note first) and saves before the window
 * closes and when the editor leaves the screen. Shortcuts work in the pane the keyboard is in ([isActive]). The
 * [viewModel] belongs to the vault's pane, so it outlives one note; the side panel's requests go to [sidePanel].
 * Only the active pane's note shows the [footer], whose connections follow that note.
 */
@Composable
fun EditorScreen(
    notePath: RelativePath,
    viewModel: EditorViewModel,
    platformConventions: PlatformConventions,
    callbacks: EditorCallbacks,
    pane: EditorPaneTools,
    sidePanel: SidePanelHost,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    dayNeighbors: DayNeighbors? = null,
    isBookmarked: Boolean = false,
    footer: NoteFooter? = null
) {
    val state by viewModel.state.collectAsState()

    val flushed = remember(viewModel) { Channel<Unit>(capacity = Channel.CONFLATED) }

    val textFocusRequester = remember { FocusRequester() }

    val onIntent = remember(viewModel, sidePanel) {
        routerOf(viewModel = viewModel, sidePanel = sidePanel)
    }

    LaunchedEffect(notePath) {
        callbacks.onBeforeOpen(notePath)
        viewModel.onIntent(intent = EditorIntent.OnOpen(path = notePath))
    }

    fun revealHeading(heading: OutlineHeading) {
        sidePanel.isOverlayOpen = false
        pane.tracker.reveal(heading = heading)
    }

    EditorEffects(
        viewModel = viewModel,
        flushed = flushed,
        textFocusRequester = textFocusRequester,
        callbacks = callbacks,
        onRevealHeading = { revealHeading(it) }
    )

    DisposableEffect(viewModel) {
        onDispose { viewModel.onIntent(intent = EditorIntent.OnFlushRequest) }
    }

    if (isActive) {
        EditorShortcuts(platformConventions = platformConventions, onIntent = onIntent)
    }

    FlushBeforeWindowClose(viewModel = viewModel, flushed = flushed)

    EditorContent(
        state = state,
        buffer = viewModel.buffer,
        platformConventions = platformConventions,
        onIntent = onIntent,
        modifier = modifier,
        textFocusRequester = textFocusRequester,
        outlineTracker = pane.tracker,
        outlineFocus = sidePanel.outline.takeIf { isActive },
        footer = footer.takeIf { isActive },
        foot = pane.foot,
        dayNeighbors = dayNeighbors,
        isBookmarked = isBookmarked,
        scrollMemory = pane.scrollMemory
    )
}

/** The editor's intents to [viewModel], except the side panel's requests, which go to [sidePanel]. */
private fun routerOf(
    viewModel: EditorViewModel,
    sidePanel: SidePanelHost
): (EditorIntent) -> Unit = { intent ->
    if (SidePanelHost.isRequest(intent = intent)) {
        sidePanel.onIntent(intent = intent)
    } else {
        viewModel.onIntent(intent)
    }
}

/** Saves the note before the window closes, waiting for that save ([flushed]) rather than one asked for earlier. */
@Composable
private fun FlushBeforeWindowClose(viewModel: EditorViewModel, flushed: Channel<Unit>) {
    BeforeWindowClose {
        while (flushed.tryReceive().isSuccess) {
            // A flush from an earlier save is not this one: wait for the save asked for now.
        }

        viewModel.onIntent(intent = EditorIntent.OnFlushRequest)
        flushed.receive()
    }
}

/** What the editor asks of the window around it: the callbacks, the end of a flush, and the keyboard for its text. */
@Composable
private fun EditorEffects(
    viewModel: EditorViewModel,
    flushed: Channel<Unit>,
    textFocusRequester: FocusRequester,
    callbacks: EditorCallbacks,
    onRevealHeading: (OutlineHeading) -> Unit
) {
    val current by rememberUpdatedState(newValue = callbacks)
    val currentOnRevealHeading by rememberUpdatedState(newValue = onRevealHeading)

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                EditorEffect.Closed -> current.onClosed()
                EditorEffect.Flushed -> flushed.trySend(element = Unit)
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
                EditorEffect.FocusText -> focusText(requester = textFocusRequester)
                is EditorEffect.RevealHeading -> currentOnRevealHeading(effect.heading)
                is EditorEffect.DayStep -> current.onDayStep(effect.step)
            }
        }
    }
}

/**
 * Gives the keyboard to the note's text once the text field that replaced the loading skeleton is there, which takes
 * more than one frame.
 */
private suspend fun focusText(requester: FocusRequester) {
    repeat(times = FOCUS_FRAMES) {
        withFrameNanos { }

        try {
            if (requester.requestFocus()) return
        } catch (_: IllegalStateException) {
            // The text is not shown yet, or the note failed to open or was closed meanwhile.
        }
    }
}

private const val FOCUS_FRAMES = 5

/** Save, Find in note, Source and toggling a task work whatever has focus while the editor's pane is active. */
@Composable
private fun EditorShortcuts(
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
) {
    WindowShortcut(shortcut = platformConventions.saveShortcut) {
        onIntent(EditorIntent.OnSaveShortcut)
    }

    WindowShortcut(shortcut = platformConventions.findShortcut) {
        onIntent(EditorIntent.OnFindOpen)
    }

    WindowShortcut(shortcut = platformConventions.toggleSourceShortcut) {
        onIntent(EditorIntent.OnSourceModeToggle)
    }

    WindowShortcut(shortcut = platformConventions.toggleTaskShortcut) {
        onIntent(EditorIntent.OnTaskToggleShortcut)
    }
}

@Preview
@Composable
private fun EditorScreenPreview() {
    NotekeaPreviewThemes {
        Box(
            modifier = Modifier.size(width = PREVIEW_WIDTH_DP.dp, height = PREVIEW_HEIGHT_DP.dp)
        ) {
            EditorContent(
                state = EditorPreviewData.state(),
                buffer = EditorPreviewData.buffer(),
                platformConventions = EditorPreviewData.platformConventions,
                onIntent = {}
            )
        }
    }
}
