package app.notekea.shell.presentation.follow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.clips.domain.UpdateStep
import app.notekea.clips.presentation.ClipDialog
import app.notekea.clips.presentation.ClipEffect
import app.notekea.clips.presentation.ClipIntent
import app.notekea.clips.presentation.ClipState
import app.notekea.clips.presentation.ClipUpdateDialog
import app.notekea.clips.presentation.ClipViewModel
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.platform.domain.DialogButtonOrder
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.LocalNoteLooks
import app.notekea.core.presentation.designsystem.theme.NoteLooks
import app.notekea.core.presentation.platform.LocalChatAsker
import app.notekea.core.presentation.platform.LocalGraphOpener
import app.notekea.shell.presentation.tabs.openGraphAround
import app.notekea.core.presentation.platform.LocalWebSourceUpdater
import app.notekea.core.presentation.platform.LocalWindowLoading
import app.notekea.core.presentation.platform.LocalWindowWebSources
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.search.presentation.index.SearchIndexViewModel
import app.notekea.shell.presentation.tabs.FollowSuggestions
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.VaultTreeState

/** What the chat and the clip dialog follow while the vault is open: the chat's notes and steps, a clip's note. */
@Composable
internal fun FollowAssistants(
    chat: ChatViewModel,
    clip: ClipViewModel,
    state: VaultTreeState,
    viewModels: WorkspaceViewModels,
    editors: PaneEditors,
    searchIndex: SearchIndexViewModel
) {
    FollowChat(chat, state, viewModels, editors, searchIndex)

    FollowSuggestions(chat = chat, viewModels = viewModels, state = state)

    ReportLoaded(vaultPath = state.vaultPath, isLoading = state.isLoading)

    ReportWebSources(clip = clip)

    ClipsOf(
        clip = clip,
        workspace = viewModels.workspace,
        buttonOrder = state.platformConventions.dialogButtonOrder,
        onRewritten = { path, original ->
            viewModels.editors.forEach {
                it.onIntent(
                    intent = EditorIntent.OnNoteRewritten(path = path, original = original)
                )
            }
        }
    )
}

// Settings → General is drawn over the window: it is told when this vault's web sources were last updated and how
// to update them now, without the update's own dialog, which Settings would cover.
@Composable
private fun ReportWebSources(clip: ClipViewModel) {
    val sources = LocalWindowWebSources.current
    val state by clip.state.collectAsState()

    LaunchedEffect(state.daysSinceUpdate, state.update, state.hasUpdateFailed) {
        sources.daysSinceUpdate = state.daysSinceUpdate
        sources.isUpdating = state.update is UpdateStep.Reading
        sources.hasFailed = state.hasUpdateFailed
    }

    DisposableEffect(clip) {
        sources.updateNow = { updateAll(clip = clip) }

        onDispose {
            sources.updateNow = null
            sources.daysSinceUpdate = null
            sources.isUpdating = false
            sources.hasFailed = false
        }
    }
}

private fun updateAll(clip: ClipViewModel) = clip.onIntent(
    intent = ClipIntent.OnUpdate(path = WebSourcesFolder.PATH, isShown = false)
)

// The window is told once this vault's first scan ended, and that it is gone when the vault closes.
@Composable
private fun ReportLoaded(vaultPath: String, isLoading: Boolean) {
    val loading = LocalWindowLoading.current

    LaunchedEffect(vaultPath, isLoading) {
        if (!isLoading) loading.loadedVault = vaultPath
    }

    DisposableEffect(vaultPath) {
        onDispose {
            if (loading.loadedVault == vaultPath) loading.loadedVault = null
        }
    }
}

/** The clip dialog over the workspace (4.4), and the clipped note opened in a tab once it is written. */
@Composable
internal fun ClipsOf(
    clip: ClipViewModel,
    workspace: WorkspaceViewModel,
    buttonOrder: DialogButtonOrder,
    onRewritten: (RelativePath, String) -> Unit = { _, _ -> }
) {
    val state by clip.state.collectAsState()

    LaunchedEffect(clip) {
        clip.effects.collect { effect ->
            when (effect) {
                is ClipEffect.Opened -> {
                    workspace.onIntent(intent = WorkspaceIntent.OnOpen(path = effect.path))
                }

                // A note an update rewrote is read again by an editor that has it open, its unsaved edits kept on
                // the text it was rewritten from.
                is ClipEffect.Rewritten -> {
                    effect.originals.forEach { (path, original) -> onRewritten(path, original) }
                }
            }
        }
    }

    ClipDialog(state = state, buttonOrder = buttonOrder, onIntent = clip::onIntent)

    ClipUpdateDialog(state = state, onIntent = clip::onIntent)
}

/**
 * What [content] reads of the open vault wherever it is drawn: how its notes look, and what the tree's menu offers:
 * the update of its web sources ([clip]), requests to the [chat] and a note's graph, shown in the window ([viewModels]).
 */
@Composable
internal fun WithVaultLocals(
    looks: NoteLooks,
    clip: ClipViewModel,
    chat: ChatViewModel,
    viewModels: WorkspaceViewModels,
    content: @Composable () -> Unit
) {
    val update = { path: RelativePath -> clip.onIntent(intent = ClipIntent.OnUpdate(path = path)) }
    val ask = chatAsker(chat = chat, workspace = viewModels.workspace)

    CompositionLocalProvider(
        LocalNoteLooks provides looks,
        LocalWebSourceUpdater provides update,
        LocalChatAsker provides ask,
        LocalGraphOpener provides { note -> openGraphAround(viewModels = viewModels, note = note) },
        LocalVaultClips provides clip,
        content = content
    )
}

@Preview
@Composable
private fun WithVaultLocalsPreview() {
    NotekeaPreviewThemes {
        ClipUpdateDialog(state = ClipState(isUpdateShown = true), onIntent = {})
    }
}

@Preview
@Composable
private fun ClipsOfPreview() {
    NotekeaPreviewThemes {
        ClipDialog(
            state = ClipState(isOpen = true),
            buttonOrder = DialogButtonOrder.CANCEL_THEN_PRIMARY,
            onIntent = {}
        )
    }
}

@Preview
@Composable
private fun FollowAssistantsPreview() {
    NotekeaPreviewThemes {
        ClipDialog(
            state = ClipState(isOpen = true, url = "https://example.com/sleep"),
            buttonOrder = DialogButtonOrder.CANCEL_THEN_PRIMARY,
            onIntent = {}
        )
    }
}
