package app.notekea.shell.presentation.follow

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.connections.presentation.ConnectionActions
import app.notekea.connections.presentation.FollowNoteMentions
import app.notekea.connections.presentation.FollowRelatedNotes
import app.notekea.connections.presentation.NoteMentionsState
import app.notekea.connections.presentation.NoteMentionsViewModel
import app.notekea.connections.presentation.RelatedNotesState
import app.notekea.connections.presentation.RelatedNotesViewModel
import app.notekea.connections.presentation.mentionItems
import app.notekea.connections.presentation.relatedItems
import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.sidepanel.SidePanelHost
import app.notekea.editor.presentation.view.NoteFooter
import app.notekea.editor.presentation.viewmodel.EditorViewModel
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import app.notekea.tree.presentation.model.VaultTreeState

private const val FOOT_LINE = "foot-line"

/** The side panel's host, with the vault's [chat]; its requests go to the tabs ([workspace]). */
internal fun chatSidePanel(workspace: WorkspaceViewModel, chat: ChatViewModel): SidePanelHost =
    SidePanelHost(
        send = { workspace.onIntent(intent = workspaceIntentOf(intent = it)) },
        chat = { inputFocus -> VaultChatPanel(chat = chat, inputFocus = inputFocus) }
    )

/**
 * The active note's connections at its foot: "Linked from" and "Mentioned without a link" ([mentions]), then
 * "Related" ([related]), under a line that ends the note, read from their states in the page's list. A row opens its note (a mention where it names
 * the open one), opens it beside, or links to it at the active editor's cursor, among the vault's [notes].
 */
internal fun connectionsFooter(
    workspace: WorkspaceViewModel,
    related: RelatedNotesViewModel,
    mentions: NoteMentionsViewModel,
    states: Pair<State<RelatedNotesState>, State<NoteMentionsState>>,
    editors: PaneEditors,
    notes: () -> Set<RelativePath>
): NoteFooter {
    val actions = connectionActions(workspace = workspace, editors = editors, notes = notes)
    val (relatedState, mentionsState) = states

    return NoteFooter { page ->
        val shown = mentionsState.value

        val isEmpty =
            !shown.showsLinked &&
                !shown.showsUnlinked &&
                !relatedState.value.isShown

        if (isEmpty) return@NoteFooter

        item(key = FOOT_LINE, contentType = FOOT_LINE) {
            page {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = NotekeaDimensions.SpacingM),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }

        listOf(true, false).forEach { isLinked ->
            mentionItems(
                state = mentionsState.value,
                isLinked = isLinked,
                onIntent = mentions::onIntent,
                actions = actions,
                page = page
            )
        }

        relatedItems(
            state = relatedState.value,
            onIntent = related::onIntent,
            actions = actions,
            page = page
        )
    }
}

/** What Connections' rows do on the tabs and the [editors]. */
internal fun connectionActions(
    workspace: WorkspaceViewModel,
    editors: PaneEditors,
    notes: () -> Set<RelativePath>
): ConnectionActions {
    fun reveal(path: RelativePath, range: IntRange, isShownOnly: Boolean = false) {
        workspace.onIntent(intent = WorkspaceIntent.OnOpen(path = path))

        // A document opens in its own tab at the passage, not in a note's editor.
        if (DocumentFormat.of(path = path) != null) {
            return editors.documents.reveal(path = path, range = range)
        }

        editors.of(path = path).onIntent(
            intent = EditorIntent.OnRevealRequest(
                path = path,
                range = range,
                isShownOnly = isShownOnly
            )
        )
    }

    fun insertLink(path: RelativePath) {
        val target = LinkResolver(notePaths = notes()).wikiTarget(path = path)

        val link = FormatAction.NoteLink(
            target = target,
            path = path,
            source = editors.active.state.value.notePath
        )

        editors.active.onIntent(intent = EditorIntent.OnFormat(action = link))
    }

    return ConnectionActions(
        onOpen = { workspace.onIntent(intent = WorkspaceIntent.OnOpen(path = it)) },
        onReveal = { path, range -> reveal(path, range) },
        onOpenBeside = { workspace.onIntent(intent = WorkspaceIntent.OnOpenBeside(path = it)) },
        onInsertLink = { insertLink(it) },
        onShow = { path, range -> reveal(path, range, isShownOnly = true) }
    )
}

/**
 * Connections follow the vault: Related the active [editor]'s note, its edits and the index's
 * runs ([isIndexReady]); Linked and Unlinked the note and the [tree]'s notes, whatever the index does.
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
        buffer = editor.buffer,
        notes = tree.tree.notes.keys,
        isIndexReady = isIndexReady,
        onIntent = related::onIntent,
        note = editorState.notePath
    )

    FollowNoteMentions(
        notes = tree.tree.notes,
        onIntent = mentions::onIntent,
        note = editorState.notePath
    )
}

/** The side panel's requests from the editor's toolbar and outline, as the tabs' intents. */
internal fun workspaceIntentOf(intent: EditorIntent): WorkspaceIntent = when (intent) {
    is EditorIntent.OnSidePanelResize -> {
        WorkspaceIntent.OnSidePanelResize(widthDp = intent.widthDp)
    }

    EditorIntent.OnOutlineFocusRequest -> {
        WorkspaceIntent.OnOutlineFocusRequest
    }

    else -> {
        WorkspaceIntent.OnSidePanelToggle
    }
}
