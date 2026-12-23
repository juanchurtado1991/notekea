package app.notekea.shell.presentation.follow

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.ai.domain.ActiveModelStore
import app.notekea.ai.domain.InstallProgress
import app.notekea.ai.domain.InstallSession
import app.notekea.ai.domain.ModelInstaller
import app.notekea.ai.domain.modelChangesOf
import app.notekea.ai.presentation.ModelDownloadEffect
import app.notekea.ai.presentation.ModelDownloadState
import app.notekea.ai.presentation.ModelDownloadStatus
import app.notekea.ai.presentation.ModelDownloadViewModel
import app.notekea.chat.presentation.ChatPanel
import app.notekea.chat.presentation.model.ChatEffect
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatState
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.llm.domain.ModelSize
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.platform.BeforeWindowClose
import app.notekea.core.presentation.platform.LocalWindowDialogs
import app.notekea.core.presentation.platform.WindowDialog
import app.notekea.search.presentation.index.SearchIndexState
import app.notekea.search.presentation.index.SearchIndexStatus
import app.notekea.search.presentation.index.SearchIndexViewModel
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.VaultTreeState
import kotlinx.coroutines.CompletableDeferred
import org.koin.compose.koinInject

private const val PREVIEW_DONE_BYTES = 420L
private const val PREVIEW_TOTAL_BYTES = 1_000L
private const val PREVIEW_READY_NOTES = 40

/** The side panel's chat; its question field takes the keyboard from [inputFocus] (`Mod+L`). */
@Composable
internal fun VaultChatPanel(chat: ChatViewModel, inputFocus: FocusRequester) {
    val state by chat.state.collectAsState()
    ChatPanel(state, chat::onIntent, inputFocus)
}

/**
 * Asks the [chat] a request as a new task and shows the chat; one it cannot ask now (no model, an answer under way) is
 * not asked, and the chat shows why.
 */
internal fun chatAsker(
    chat: ChatViewModel,
    workspace: WorkspaceViewModel
): (String) -> Unit = { request ->
    workspace.onIntent(WorkspaceIntent.OnChatFocusRequest)
    chat.onIntent(ChatIntent.OnRequest(request))
}

/**
 * The chat follows the vault: the [tree]'s notes, the index's runs and the active pane's note, for its scopes; a source
 * opens its note at the passage, and "Choose a model" opens Settings at AI model.
 */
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

    FollowChatChanges(chat)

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

    // A model downloaded while the chat shows is used at once: the chat said there was none until shown again.
    LaunchedEffect(chat, models, installer) {
        modelChangesOf(models = models, installer = installer).collect {
            chat.onIntent(ChatIntent.OnModelChange)
        }
    }

    LaunchedEffect(chat, isIndexReady) {
        chat.onIntent(ChatIntent.OnIndexChange(isIndexReady))
    }

    val activePath = tabs.workspace.activePath

    // The note of the tab in front, and none when it is a PDF, a view or nothing at all: the editor still holds
    // the last note it showed, which is not what is in front.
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

/** What the [chat] is changing in the vault ends before the window or the vault closes, as the tree's links do. */
@Composable
internal fun FollowChatChanges(chat: ChatViewModel) = BeforeWindowClose {
    val ended = CompletableDeferred<Unit>()
    chat.onIntent(ChatIntent.OnFlushRequest(ended))
    ended.await()
}

/**
 * The status bar's AI entries: the chat model's installation while running (a click opens Settings → AI model) and the
 * search index's status.
 */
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

@Preview
@Composable
private fun VaultChatPanelPreview() {
    NotekeaPreviewThemes {
        ChatPanel(
            ChatState(),
            {},
            remember { FocusRequester() }
        )
    }
}

@Preview
@Composable
private fun AiStatusOfPreview() {
    NotekeaPreviewThemes {
        Row {
            ModelDownloadStatus(
                ModelDownloadState(
                    InstallSession(
                        ModelSize.STANDARD,
                        InstallProgress.Downloading(
                            PREVIEW_DONE_BYTES,
                            PREVIEW_TOTAL_BYTES
                        )
                    )
                ),
                {}
            )

            SearchIndexStatus(
                SearchIndexState(readyNotes = PREVIEW_READY_NOTES),
                {}
            )
        }
    }
}
