package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.viewmodel.ChatViewModel
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.platform.LocalWindowDialogs
import app.notekea.core.presentation.platform.WindowDialog
import app.notekea.core.presentation.platform.WindowDialogs
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.resources.Res
import app.notekea.resources.tree_cards_of_note
import app.notekea.search.presentation.switcher.QuickSwitcherIntent
import app.notekea.search.presentation.switcher.QuickSwitcherMode
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.follow.chatAsker
import app.notekea.shell.presentation.vaultViewModelKey
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.suggestions.domain.Tip
import app.notekea.suggestions.domain.TipTry
import app.notekea.suggestions.presentation.SuggestionsEffect
import app.notekea.suggestions.presentation.SuggestionsIntent
import app.notekea.suggestions.presentation.SuggestionsState
import app.notekea.suggestions.presentation.SuggestionsViewModel
import app.notekea.suggestions.presentation.view.SuggestionsContent
import app.notekea.suggestions.presentation.view.promptOf
import app.notekea.templates.presentation.TemplatePickerIntent
import app.notekea.templates.presentation.TemplateTarget
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import app.notekea.tree.presentation.tags.TagPickerIntent
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The Suggestions tab of the vault at [vaultPath]. */
@Composable
internal fun SuggestionsTab(vaultPath: String) {
    val suggestions = suggestionsOf(vaultPath = vaultPath)
    val state by suggestions.state.collectAsState()
    SuggestionsContent(state = state, onIntent = suggestions::onIntent)
}

/**
 * What the suggestions follow while the vault is open: its notes, looked at a moment after they change, and whether
 * the tab shows. Their actions reach the window: a note opened at its place, made from a link, two compared side by
 * side, a note written reaching its editors, and a tip's Try it opening what it teaches.
 */
@Composable
internal fun FollowSuggestions(
    chat: ChatViewModel,
    viewModels: WorkspaceViewModels,
    state: VaultTreeState
) {
    val suggestions = suggestionsOf(vaultPath = state.vaultPath)
    val tabs by viewModels.workspace.state.collectAsState()
    val isShown = tabs.workspace.panes.any { it.activePath == Workspace.SUGGESTIONS }
    val dialogs = LocalWindowDialogs.current

    LaunchedEffect(suggestions, state.tree.notes, state.tree.attachments) {
        val change = SuggestionsIntent.OnVaultChange(
            notes = state.tree.notes.values,
            attachments = state.tree.attachments.keys
        )

        suggestions.onIntent(intent = change)
    }

    LaunchedEffect(suggestions, isShown) {
        suggestions.onIntent(intent = SuggestionsIntent.OnShownChange(isShown = isShown))
    }

    LaunchedEffect(suggestions) {
        suggestions.effects.collect { effect ->
            when (effect) {
                is SuggestionsEffect.TryTip -> {
                    tryTip(tip = effect.tip, chat, viewModels, dialogs)
                }

                is SuggestionsEffect.MakeCards -> {
                    askCards(path = effect.path, chat = chat, viewModels = viewModels)
                }

                else -> {
                    followed(effect = effect, viewModels = viewModels)
                }
            }
        }
    }
}

private fun followed(effect: SuggestionsEffect, viewModels: WorkspaceViewModels) {
    val workspace = viewModels.workspace

    when (effect) {
        is SuggestionsEffect.OpenNote -> {
            workspace.onIntent(intent = WorkspaceIntent.OnOpen(path = effect.path))
            val pane = workspace.state.value.workspace.paneOpening(path = effect.path)
            val reveal = EditorIntent.OnRevealRequest(path = effect.path, range = effect.place)
            viewModels.editors[pane].onIntent(intent = reveal)
        }

        is SuggestionsEffect.CreateNote -> {
            val follow = VaultTreeIntent.OnFollowLink(
                source = effect.source,
                target = effect.target,
                kind = LinkKind.WIKI
            )

            viewModels.tree.onIntent(intent = follow)
        }

        is SuggestionsEffect.MoveNote -> {
            viewModels.tree.onIntent(
                intent = VaultTreeIntent.OnMoveInto(path = effect.path, folder = effect.folder)
            )
        }

        is SuggestionsEffect.Compare -> {
            workspace.onIntent(intent = WorkspaceIntent.OnOpen(path = effect.path))
            workspace.onIntent(intent = WorkspaceIntent.OnOpenBeside(path = effect.other))
        }

        is SuggestionsEffect.NoteRewritten -> {
            val rewritten = EditorIntent.OnNoteRewritten(
                path = effect.path,
                original = effect.original
            )

            viewModels.editors.forEach { it.onIntent(intent = rewritten) }
        }

        is SuggestionsEffect.TryTip, is SuggestionsEffect.MakeCards -> {}
    }
}

// The note's cards asked of the chat, as its menu in the tree asks them.
private suspend fun askCards(
    path: RelativePath,
    chat: ChatViewModel,
    viewModels: WorkspaceViewModels
) {
    val request = getString(resource = Res.string.tree_cards_of_note, path.bare())
    chatAsker(chat = chat, workspace = viewModels.workspace)(request)
}

// What a tip's Try it opens: the chat with its request written (not sent), the feature, or its dialog.
private suspend fun tryTip(
    tip: Tip,
    chat: ChatViewModel,
    viewModels: WorkspaceViewModels,
    dialogs: WindowDialogs
) {
    val workspace = viewModels.workspace

    val open = { path: RelativePath ->
        workspace.onIntent(intent = WorkspaceIntent.OnOpen(path = path))
    }

    when (tip.tryIt) {
        TipTry.CHAT -> {
            workspace.onIntent(intent = WorkspaceIntent.OnChatFocusRequest)
            val prompt = promptOf(tip = tip)?.let { getString(resource = it) }.orEmpty()
            chat.onIntent(intent = ChatIntent.OnQuestionChange(text = prompt))
        }

        TipTry.QUICK_SWITCHER -> {
            viewModels.onSwitcher(QuickSwitcherIntent.OnOpen(mode = QuickSwitcherMode.NOTES))
        }

        TipTry.TASKS -> {
            open(Workspace.TASKS)
        }

        TipTry.TEMPLATES -> {
            val picker = TemplatePickerIntent.OnOpen(target = TemplateTarget.CurrentNote)
            viewModels.onTemplatePicker(picker)
        }

        TipTry.TAGS -> {
            viewModels.onTagPicker(TagPickerIntent.OnOpen())
        }

        TipTry.WEB_CLIP -> {
            viewModels.onClipRequest()
        }

        TipTry.STUDY -> {
            open(Workspace.STUDY)
        }

        TipTry.CHARTS -> {
            open(Workspace.CHARTS)
        }

        TipTry.SYNC -> {
            dialogs.shown = WindowDialog.SYNC
        }

        null -> {}
    }
}

// The vault's suggestions, the window's own view model.
@Composable
private fun suggestionsOf(vaultPath: String): SuggestionsViewModel = koinViewModel(
    key = vaultViewModelKey<SuggestionsViewModel>(vaultPath = vaultPath)
) { parametersOf(vaultPath) }

@Preview
@Composable
private fun SuggestionsTabPreview() {
    NotekeaPreviewThemes {
        SuggestionsContent(state = SuggestionsState(isLoading = false), onIntent = {})
    }
}
