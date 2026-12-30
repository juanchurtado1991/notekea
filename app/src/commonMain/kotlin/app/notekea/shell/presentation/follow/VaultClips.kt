package app.notekea.shell.presentation.follow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.LocalNoteLooks
import app.notekea.core.designsystem.theme.NoteLooks
import app.notekea.core.notes.domain.files.WebSourcesFolder
import app.notekea.core.ui.environment.LocalChatAsker
import app.notekea.core.ui.environment.LocalGraphOpener
import app.notekea.core.ui.environment.LocalWebSourceUpdater
import app.notekea.core.ui.environment.LocalWindowWebSources
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import app.notekea.feature.clips.domain.update.UpdateStep
import app.notekea.feature.clips.presentation.ClipDialog
import app.notekea.feature.clips.presentation.ClipEffect
import app.notekea.feature.clips.presentation.ClipIntent
import app.notekea.feature.clips.presentation.ClipUpdateDialog
import app.notekea.feature.clips.presentation.ClipViewModel
import app.notekea.feature.search.presentation.index.SearchIndexViewModel
import app.notekea.feature.tree.presentation.model.VaultTreeState
import app.notekea.shell.presentation.tabs.FollowSuggestions
import app.notekea.shell.presentation.tabs.openGraphAround
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import app.notekea.shell.presentation.workspace.WorkspaceViewModels

@Composable
internal fun FollowAssistants(
    chat: ChatViewModel,
    clip: ClipViewModel,
    state: VaultTreeState,
    viewModels: WorkspaceViewModels,
    searchIndex: SearchIndexViewModel
) {
    FollowChat(chat, state, viewModels, searchIndex)

    FollowChatVaultChanges(state.vaultPath, viewModels)

    FollowSuggestions(chat, viewModels, state)

    ReportLoaded(state.vaultPath, state.isLoading)

    ReportWebSources(clip)

    ClipsOf(
        clip,
        viewModels.workspace,
        viewModels::noteRewritten
    )
}

@Composable
private fun ReportWebSources(clip: ClipViewModel) {
    val sources = LocalWindowWebSources.current
    val state by clip.state.collectAsState()
    val update = state.update

    LaunchedEffect(update) {
        sources.daysSinceUpdate = update.daysSinceLast
        sources.isUpdating = update.step is UpdateStep.Reading
        sources.hasFailed = update.hasFailed
    }

    DisposableEffect(clip) {
        sources.updateNow = { updateAll(clip) }

        onDispose {
            sources.updateNow = null
            sources.daysSinceUpdate = null
            sources.isUpdating = false
            sources.hasFailed = false
        }
    }
}

private fun updateAll(clip: ClipViewModel) = clip.onIntent(ClipIntent.OnUpdate(WebSourcesFolder.PATH, false))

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

@Composable
internal fun ClipsOf(
    clip: ClipViewModel,
    workspace: WorkspaceViewModel,
    onRewritten: (RelativePath) -> Unit = {}
) {
    val state by clip.state.collectAsState()

    LaunchedEffect(clip) {
        clip.effects.collect { effect ->
            when (effect) {
                is ClipEffect.Opened -> {
                    workspace.onIntent(WorkspaceIntent.OnOpen(effect.path))
                }

                is ClipEffect.Rewritten -> {
                    onRewritten(effect.path)
                }
            }
        }
    }

    ClipDialog(state.dialog, clip::onIntent)

    ClipUpdateDialog(state.update, clip::onIntent)
}

@Composable
internal fun WithVaultLocals(
    looks: NoteLooks,
    clip: ClipViewModel,
    chat: ChatViewModel,
    viewModels: WorkspaceViewModels,
    content: @Composable () -> Unit
) {
    val update = { path: RelativePath -> clip.onIntent(ClipIntent.OnUpdate(path)) }
    val ask = chatAsker(chat, viewModels.workspace)

    CompositionLocalProvider(
        LocalNoteLooks provides looks,
        LocalWebSourceUpdater provides update,
        LocalChatAsker provides ask,
        LocalGraphOpener provides { note -> openGraphAround(viewModels, note) },
        LocalVaultClips provides clip,
        content = content
    )
}
