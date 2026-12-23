package app.notekea.shell.presentation.follow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.connections.presentation.ConnectionActions
import app.notekea.connections.presentation.FollowNoteMentions
import app.notekea.connections.presentation.FollowRelatedNotes
import app.notekea.connections.presentation.NoteMentionsState
import app.notekea.connections.presentation.NoteMentionsViewModel
import app.notekea.connections.presentation.RelatedNotesState
import app.notekea.connections.presentation.RelatedNotesViewModel
import app.notekea.connections.presentation.connectionItems
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.view.NoteFooter
import app.notekea.editor.presentation.viewmodel.EditorViewModel
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import app.notekea.shell.presentation.workspace.sidepanel.SidePanelHost
import app.notekea.tree.presentation.model.VaultTreeState

/** The side panel's host with the vault's [chat]; its requests go to the tabs ([workspace]). */
internal fun chatSidePanel(workspace: WorkspaceViewModel, chat: ChatViewModel): SidePanelHost = SidePanelHost(
    workspace::onIntent,
    { inputFocus -> VaultChatPanel(chat, inputFocus) }
)

/**
 * The active note's connections at its foot: "Linked from" and "Mentioned without a link" ([mentions]), then "Related"
 * ([related]). A row opens its note (a mention where it names the open one), opens it beside, or links to it at the
 * active editor's cursor.
 */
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

/** What Connections' rows do on the tabs and the [editors]. */
internal fun connectionActions(
    editors: PaneEditors,
    notes: () -> Set<RelativePath>
): ConnectionActions {
    val workspace = editors.workspace

    fun reveal(path: RelativePath, range: IntRange, isShownOnly: Boolean = false) {
        workspace.onIntent(WorkspaceIntent.OnOpen(path))

        // A document opens in its own tab at the passage, not in a note's editor.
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

/** A link to [path] from the active editor's note, written as the vault's [notes] resolve it. */
internal fun noteLinkTo(
    path: RelativePath,
    notes: Collection<RelativePath>,
    editors: PaneEditors
): FormatAction.NoteLink {
    val source = editors.active.state.value.notePath
    val target = LinkResolver(notePaths = notes).wikiTarget(path, source ?: path)
    return FormatAction.NoteLink(target, path, source)
}

/**
 * Connections follow the vault: Related the active [editor]'s note, its edits and the index's runs; Linked and Unlinked
 * the note and the [tree]'s notes, whatever the index does.
 */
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
