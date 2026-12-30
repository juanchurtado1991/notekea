package app.notekea.shell.presentation.follow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.focus.FocusRequester
import app.notekea.ai.domain.ActiveModelStore
import app.notekea.ai.domain.ModelInstaller
import app.notekea.ai.domain.modelChangesOf
import app.notekea.ai.presentation.ModelDownloadEffect
import app.notekea.ai.presentation.ModelDownloadStatus
import app.notekea.ai.presentation.ModelDownloadViewModel
import app.notekea.chat.presentation.ChatPanel
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.presentation.platform.BeforeWindowClose
import app.notekea.core.presentation.platform.LocalWindowDialogs
import app.notekea.core.presentation.platform.WindowDialog
import app.notekea.search.presentation.index.SearchIndexStatus
import app.notekea.search.presentation.index.SearchIndexViewModel
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.VaultTreeState
import kotlinx.coroutines.CompletableDeferred
import org.koin.compose.koinInject

@Composable
internal fun VaultChatPanel(chat: ChatViewModel, inputFocus: FocusRequester) {
    val state by chat.state.collectAsState()
    ChatPanel(state, chat::onIntent, inputFocus)
}

internal fun chatAsker(chat: ChatViewModel, workspace: WorkspaceViewModel): (String) -> Unit = { request ->
    workspace.onIntent(WorkspaceIntent.OnChatFocusRequest)
    chat.onIntent(ChatIntent.OnRequest(request))
}

@Composable
internal fun FollowChat(
    chat: ChatViewModel,
    tree: VaultTreeState,
    viewModels: WorkspaceViewModels,
    searchIndex: SearchIndexViewModel
) {
    val workspace = viewModels.workspace
    val editors = viewModels.editors
    val tabs by workspace.state.collectAsState()
    val indexState by searchIndex.state.collectAsState()
    val activeEditor = remember(editors, tabs.workspace.activePane) { editors.active }
    val editorState by activeEditor.state.collectAsState()
    val dialogs = LocalWindowDialogs.current
    val currentNotes by rememberUpdatedState(tree.tree.notes.keys)
    val isIndexReady = indexState.isReady

    LaunchedEffect(chat, tree.tree.notes, tree.tree.attachments, tree.tree.folders) {
        chat.onIntent(
            ChatIntent.OnNotesChange(
                tree.tree.readable,
                tree.tree.charts,
                tree.tree.folders
            )
        )
    }

    val models = koinInject<ActiveModelStore>()
    val installer = koinInject<ModelInstaller>()

    // A model downloaded while the chat shows would otherwise be missing until the chat is shown again.
    LaunchedEffect(chat, models, installer) {
        modelChangesOf(models = models, installer = installer).collect {
            chat.onIntent(ChatIntent.OnModelChange)
        }
    }

    LaunchedEffect(chat, isIndexReady) {
        chat.onIntent(ChatIntent.OnIndexChange(isIndexReady))
    }

    val activePath = tabs.workspace.activePath

    // The editor still holds its last note when a PDF, view or nothing is in front.
    val activeNote = editorState.notePath?.takeIf { it == activePath }

    LaunchedEffect(chat, activeNote) {
        chat.onIntent(ChatIntent.OnActiveNoteChange(activeNote))
    }

    FollowWork(
        chat,
        activeEditor,
        editorState.outline,
        activePath?.let { tabs.kindOf(it) },
        activePath,
        dialogs.shown
    )

    LaunchedEffect(chat, viewModels) {
        val actions = connectionActions(editors) { currentNotes }

        chat.effects.collect { effect ->
            when (effect) {
                is ChatEffect.Reveal -> {
                    actions.onShow(effect.note, effect.range)
                }

                ChatEffect.OpenModelSettings -> {
                    dialogs.show(WindowDialog.AI_MODEL)
                }

                is ChatEffect.Open -> {
                    workspace.onIntent(WorkspaceIntent.OnOpen(effect.note))
                }

                is ChatEffect.Show -> {
                    showStep(effect.step, viewModels)
                }
            }
        }
    }
}

@Composable
internal fun FollowChatChanges(chat: ChatViewModel) = BeforeWindowClose {
    val ended = CompletableDeferred<Unit>()
    chat.onIntent(ChatIntent.OnFlushRequest(ended))
    ended.await()
}

@Composable
internal fun AiStatusOf(searchIndex: SearchIndexViewModel, modelDownload: ModelDownloadViewModel) {
    val indexState by searchIndex.state.collectAsState()
    val downloadState by modelDownload.state.collectAsState()
    val dialogs = LocalWindowDialogs.current

    LaunchedEffect(modelDownload) {
        modelDownload.effects.collect { effect ->
            when (effect) {
                ModelDownloadEffect.OpenSettings -> dialogs.show(WindowDialog.AI_MODEL)
            }
        }
    }

    ModelDownloadStatus(downloadState, modelDownload::onIntent)

    SearchIndexStatus(indexState, searchIndex::onIntent)
}
