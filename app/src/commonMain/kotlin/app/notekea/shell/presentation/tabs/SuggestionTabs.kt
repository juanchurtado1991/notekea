package app.notekea.shell.presentation.tabs

import androidx.compose.runtime.Composable
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.ui.window.LocalWindowDialogs
import app.notekea.core.ui.window.WindowDialog
import app.notekea.core.ui.window.WindowDialogs
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.search.presentation.switcher.QuickSwitcherIntent
import app.notekea.feature.search.presentation.switcher.QuickSwitcherMode
import app.notekea.feature.suggestions.domain.tips.Tip
import app.notekea.feature.suggestions.domain.tips.TipTry
import app.notekea.feature.suggestions.presentation.SuggestionsEffect
import app.notekea.feature.suggestions.presentation.SuggestionsIntent
import app.notekea.feature.suggestions.presentation.view.promptOf
import app.notekea.feature.templates.presentation.TemplatePickerIntent
import app.notekea.feature.templates.presentation.TemplateTarget
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import app.notekea.feature.tree.presentation.model.VaultTreeState
import app.notekea.feature.tree.presentation.tags.TagPickerIntent
import app.notekea.resources.Res
import app.notekea.resources.tree_cards_of_note
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.follow.chatAsker
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import org.jetbrains.compose.resources.getString

@Composable
internal fun FollowSuggestions(
    chat: ChatViewModel,
    viewModels: WorkspaceViewModels,
    state: VaultTreeState
) {
    val dialogs = LocalWindowDialogs.current
    val tree = state.tree

    FollowTool(
        viewModels.suggestions,
        tree.notes to tree.attachments,
        viewModels.isShown(Workspace.SUGGESTIONS),
        { SuggestionsIntent.OnVaultChange(tree.notes.values, tree.attachments.keys) },
        SuggestionsIntent::OnShownChange
    ) { effect ->
        when (effect) {
            is SuggestionsEffect.TryTip -> {
                tryTip(effect.tip, chat, viewModels, dialogs)
            }

            is SuggestionsEffect.MakeCards -> {
                askCards(effect.path, chat, viewModels)
            }

            else -> {
                followed(effect, viewModels)
            }
        }
    }
}

private fun followed(effect: SuggestionsEffect, viewModels: WorkspaceViewModels) {
    val workspace = viewModels.workspace

    when (effect) {
        is SuggestionsEffect.OpenNote -> {
            val reveal = EditorIntent.OnRevealRequest(effect.path, effect.place)
            viewModels.openNote(effect.path, reveal)
        }

        is SuggestionsEffect.CreateNote -> {
            val follow = VaultTreeIntent.OnFollowLink(
                effect.source,
                effect.target,
                LinkKind.WIKI
            )

            viewModels.tree.onIntent(follow)
        }

        is SuggestionsEffect.MoveNote -> {
            viewModels.tree.onIntent(VaultTreeIntent.OnMoveInto(effect.path, effect.folder))
        }

        is SuggestionsEffect.Compare -> {
            workspace.onIntent(WorkspaceIntent.OnCompare(effect.path, effect.other))
        }

        is SuggestionsEffect.NoteRewritten -> {
            viewModels.noteRewritten(effect.path)
        }

        SuggestionsEffect.OpenToday -> {
            viewModels.tree.onIntent(VaultTreeIntent.OnTodayClick)
        }

        is SuggestionsEffect.TryTip, is SuggestionsEffect.MakeCards -> {}
    }
}

private suspend fun askCards(
    path: RelativePath,
    chat: ChatViewModel,
    viewModels: WorkspaceViewModels
) {
    val request = getString(resource = Res.string.tree_cards_of_note, path.bare())
    chatAsker(chat = chat, workspace = viewModels.workspace)(request)
}

private suspend fun tryTip(
    tip: Tip,
    chat: ChatViewModel,
    viewModels: WorkspaceViewModels,
    dialogs: WindowDialogs
) {
    val workspace = viewModels.workspace

    val open = { path: RelativePath ->
        workspace.onIntent(WorkspaceIntent.OnOpen(path))
    }

    when (tip.tryIt) {
        TipTry.CHAT -> {
            workspace.onIntent(WorkspaceIntent.OnChatFocusRequest)
            val prompt = promptOf(tip)?.let { getString(it) }.orEmpty()
            chat.onIntent(ChatIntent.OnQuestionChange(prompt))
        }

        TipTry.QUICK_SWITCHER -> {
            viewModels.onSwitcher(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.NOTES))
        }

        TipTry.TASKS -> {
            open(Workspace.TASKS)
        }

        TipTry.TEMPLATES -> {
            val picker = TemplatePickerIntent.OnOpen(TemplateTarget.CurrentNote)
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
            dialogs.show(WindowDialog.SYNC)
        }

        null -> {}
    }
}
