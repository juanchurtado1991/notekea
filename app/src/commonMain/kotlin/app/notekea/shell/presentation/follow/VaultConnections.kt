package app.notekea.shell.presentation.follow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.notekea.core.common.files.RelativePath
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import app.notekea.feature.connections.presentation.ConnectionActions
import app.notekea.feature.connections.presentation.connectionItems
import app.notekea.feature.connections.presentation.mentions.FollowNoteMentions
import app.notekea.feature.connections.presentation.mentions.NoteMentionsState
import app.notekea.feature.connections.presentation.mentions.NoteMentionsViewModel
import app.notekea.feature.connections.presentation.related.FollowRelatedNotes
import app.notekea.feature.connections.presentation.related.RelatedNotesState
import app.notekea.feature.connections.presentation.related.RelatedNotesViewModel
import app.notekea.feature.editor.domain.editing.FormatAction
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.view.NoteFooter
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModel
import app.notekea.feature.tree.presentation.model.VaultTreeState
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import app.notekea.shell.presentation.workspace.sidepanel.SidePanelHost

internal fun chatSidePanel(workspace: WorkspaceViewModel, chat: ChatViewModel): SidePanelHost = SidePanelHost(
    workspace::onIntent,
    { inputFocus -> VaultChatPanel(chat, inputFocus) }
)

internal fun connectionsFooter(
    related: RelatedNotesViewModel,
    mentions: NoteMentionsViewModel,
    states: Pair<State<RelatedNotesState>, State<NoteMentionsState>>,
    editors: PaneEditors,
    notes: () -> Set<RelativePath>
): NoteFooter {
    val actions = connectionActions(editors, notes)
    val (relatedState, mentionsState) = states

    return NoteFooter { page ->
        connectionItems(
            relatedState.value,
            mentionsState.value,
            related::onIntent,
            mentions::onIntent,
            actions,
            page
        )
    }
}

internal fun connectionActions(editors: PaneEditors, notes: () -> Set<RelativePath>): ConnectionActions {
    val workspace = editors.workspace

    fun reveal(path: RelativePath, range: IntRange, isShownOnly: Boolean = false) {
        workspace.onIntent(WorkspaceIntent.OnOpen(path))

        if (DocumentFormat.of(path = path) != null) {
            return editors.documents.reveal(path, range)
        }

        editors.of(path = path).onIntent(
            EditorIntent.OnRevealRequest(
                path,
                range,
                isShownOnly
            )
        )
    }

    fun insertLink(path: RelativePath) {
        editors.active.onIntent(EditorIntent.OnFormat(noteLinkTo(path, notes(), editors)))
    }

    return ConnectionActions(
        { workspace.onIntent(WorkspaceIntent.OnOpen(it)) },
        { path, range -> reveal(path, range) },
        { workspace.onIntent(WorkspaceIntent.OnOpenBeside(it)) },
        { insertLink(it) },
        { path, range -> reveal(path, range, true) }
    )
}

internal fun noteLinkTo(
    path: RelativePath,
    notes: Collection<RelativePath>,
    editors: PaneEditors
): FormatAction.NoteLink {
    val source = editors.active.state.value.notePath
    val target = LinkResolver(notePaths = notes).wikiTarget(path, source ?: path)
    return FormatAction.NoteLink(target, path, source)
}

@Composable
fun FollowConnections(
    tree: VaultTreeState,
    editor: EditorViewModel,
    isIndexReady: Boolean,
    related: RelatedNotesViewModel,
    mentions: NoteMentionsViewModel
) {
    val editorState by editor.state.collectAsState()

    FollowRelatedNotes(
        editor.buffer,
        tree.tree.notes.keys,
        isIndexReady,
        related::onIntent,
        editorState.notePath
    )

    FollowNoteMentions(
        tree.tree.notes,
        mentions::onIntent,
        editorState.notePath
    )
}
