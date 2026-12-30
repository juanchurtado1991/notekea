package app.notekea.shell.presentation.follow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.platform.BeforeWindowClose
import app.notekea.core.designsystem.platform.KeepBeforeWindowClose
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.ui.shortcuts.WindowShortcut
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import app.notekea.feature.editor.domain.editing.FormatAction
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.EditorVaultEffect
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModel
import app.notekea.feature.search.presentation.switcher.QuickSwitcherEffect
import app.notekea.feature.search.presentation.switcher.QuickSwitcherIntent
import app.notekea.feature.search.presentation.switcher.QuickSwitcherMode
import app.notekea.feature.search.presentation.switcher.QuickSwitcherViewModel
import app.notekea.feature.templates.presentation.TemplatePickerEffect
import app.notekea.feature.templates.presentation.TemplatePickerIntent
import app.notekea.feature.templates.presentation.TemplatePickerViewModel
import app.notekea.feature.templates.presentation.TemplateTarget
import app.notekea.feature.tree.domain.tags.TagRanking
import app.notekea.feature.tree.presentation.model.BookmarkIntent
import app.notekea.feature.tree.presentation.model.VaultTreeEffect
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import app.notekea.feature.tree.presentation.model.VaultTreeState
import app.notekea.feature.tree.presentation.tags.TagPickerEffect
import app.notekea.feature.tree.presentation.tags.TagPickerIntent
import app.notekea.feature.tree.presentation.tags.TagPickerViewModel
import app.notekea.feature.tree.presentation.viewmodel.VaultTreeViewModel
import app.notekea.resources.Res
import app.notekea.resources.tree_untitled_note
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspace.WorkspaceEffect
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceShortcuts
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.shell.presentation.workspace.sidepanel.SidePanelHost
import kotlinx.coroutines.CompletableDeferred
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FollowWorkspace(
    state: VaultTreeState,
    viewModels: WorkspaceViewModels,
    sidePanel: SidePanelHost,
    chat: ChatViewModel
) {
    val untitledNote = stringResource(Res.string.tree_untitled_note)
    val conventions = state.platformConventions
    val tree = viewModels.tree
    val workspace = viewModels.workspace

    WindowShortcut(conventions.newNoteShortcut) {
        tree.onIntent(VaultTreeIntent.OnNewNoteClick(untitledNote))
    }

    WindowShortcut(conventions.toggleSidebarShortcut) {
        tree.onIntent(VaultTreeIntent.OnSidebarToggle)
    }

    DailyNoteShortcuts(conventions, tree::onIntent)

    WindowShortcut(conventions.bookmarkShortcut) {
        val active = workspace.state.value.workspace.activePath?.takeIf {
            it !in Workspace.TOOL_TABS
        }

        val path = active ?: tree.state.value.selectedPath

        path?.let { tree.onIntent(BookmarkIntent.OnToggle(it)) }
    }

    QuickSwitcherShortcuts(conventions, viewModels.onSwitcher)

    WorkspaceShortcuts(
        conventions,
        workspace::onIntent,
        { sidePanel.onIntent(WorkspaceIntent.OnSidePanelToggle) }
    )

    FollowTree(state, viewModels)
    FollowChanges(chat, viewModels.editors.all, tree::onIntent)

    LaunchedEffect(workspace) {
        workspace.effects.collect { effect ->
            when (effect) {
                WorkspaceEffect.FocusOutline -> {
                    sidePanel.focusOutline()
                }

                WorkspaceEffect.FocusChat -> {
                    sidePanel.focusChat()
                }

                WorkspaceEffect.UnexpectedError -> {
                    viewModels.tree.onIntent(VaultTreeIntent.OnUnexpectedError)
                }
            }
        }
    }
}

@Composable
internal fun FollowTree(state: VaultTreeState, viewModels: WorkspaceViewModels) {
    val viewModel = viewModels.tree
    val workspaceViewModel = viewModels.workspace
    val editors = viewModels.editors.all
    val workspaceState by workspaceViewModel.state.collectAsState()

    LaunchedEffect(viewModel, workspaceViewModel) {
        viewModel.effects.collect { effect ->
            followTreeEffect(effect, viewModels)
        }
    }

    // Registered before the others, so it runs after them: a tab follows what the close itself renames.
    BeforeWindowClose {
        val kept = CompletableDeferred<Unit>()
        workspaceViewModel.onIntent(WorkspaceIntent.OnFlushRequest(kept))
        kept.await()
    }

    // Registered before the editors', so it runs after them: a title renamed at close gets its links.
    BeforeWindowClose {
        val updated = CompletableDeferred<Unit>()
        viewModel.onIntent(VaultTreeIntent.OnFlushRequest(updated))
        updated.await()
    }

    LaunchedEffect(state.tree, state.isLoading) {
        workspaceViewModel.onIntent(WorkspaceIntent.OnTreeChange(state.tree, state.isLoaded))
    }

    val activePath = workspaceState.workspace.activePath
    val selected by rememberUpdatedState(state.selectedPath)

    LaunchedEffect(activePath) {
        if (activePath != null &&
            activePath != selected &&
            activePath !in Workspace.TOOL_TABS
        ) {
            viewModel.onIntent(VaultTreeIntent.OnRowSelect(activePath))
        }
    }

    val isSplit = workspaceState.workspace.isSplit

    LaunchedEffect(isSplit) {
        if (!isSplit) {
            editors.drop(n = 1).forEach { it.onIntent(EditorIntent.OnOpen(null)) }
        }
    }
}

/** The chat registers first, so it runs after saves: a long plan never takes a save's time. */
@Composable
internal fun FollowChanges(
    chat: ChatViewModel,
    editors: List<EditorViewModel>,
    onTree: (VaultTreeIntent) -> Unit
) {
    FollowChatChanges(chat)
    FollowEditors(editors, onTree)
}

@Composable
internal fun FollowEditors(editors: List<EditorViewModel>, onTree: (VaultTreeIntent) -> Unit) {
    val currentOnTree by rememberUpdatedState(onTree)

    editors.forEach { editor ->
        // Registered before the panes', so it runs after them: what their headers commit is saved too.
        KeepBeforeWindowClose {
            val flushed = CompletableDeferred<Boolean>()
            editor.onIntent(EditorIntent.OnFlushRequest(flushed))
            flushed.await()
        }

        LaunchedEffect(editor) {
            editor.vaultEffects.collect { effect ->
                val intent = when (effect) {
                    is EditorVaultEffect.Renamed -> VaultTreeIntent.OnEntryRenamed(effect.from, effect.to)
                    is EditorVaultEffect.UnsavedKept -> VaultTreeIntent.OnUnsavedKept(effect.note, effect.copy)
                }

                currentOnTree(intent)
            }
        }
    }
}

internal fun followTreeEffect(effect: VaultTreeEffect, viewModels: WorkspaceViewModels) {
    val workspace = viewModels.workspace

    when (effect) {
        is VaultTreeEffect.OpenEntry -> {
            workspace.onIntent(WorkspaceIntent.OnOpen(effect.path, effect.inBackground))
        }

        is VaultTreeEffect.EntryDeleted -> {
            workspace.onIntent(WorkspaceIntent.OnDeleted(effect.path))
        }

        is VaultTreeEffect.EntryRenamed -> {
            viewModels.entryRenamed(effect.from, effect.to)

            // Sent to every editor: only each one's queue knows which note it has open by then.
            viewModels.editors.all.forEach {
                it.onIntent(EditorIntent.OnNoteMoved(effect.from, effect.to))
            }
        }

        is VaultTreeEffect.NotesRewritten -> {
            effect.notes.forEach(viewModels::noteRewritten)
        }

        is VaultTreeEffect.ChooseTemplate -> {
            viewModels.onTemplatePicker(TemplatePickerIntent.OnOpen(TemplateTarget.NewNote(effect.folder)))
        }
    }
}

@Composable
internal fun FollowQuickSwitcher(
    switcher: QuickSwitcherViewModel,
    tree: VaultTreeViewModel,
    editors: PaneEditors,
    notes: Map<RelativePath, NoteEntry>
) {
    LaunchedEffect(switcher, notes) {
        switcher.onIntent(QuickSwitcherIntent.OnNotesChange(notes.values))
    }

    val currentNotes by rememberUpdatedState(notes)

    LaunchedEffect(switcher, tree, editors) {
        switcher.effects.collect { effect ->
            followSwitcherEffect(
                effect,
                { tree.onIntent(VaultTreeIntent.OnRevealNote(it)) },
                editors,
                currentNotes.keys
            )
        }
    }
}

/** The tree opens the note a moment later, so the target pane's editor keeps the keyboard request until then. */
internal fun followSwitcherEffect(
    effect: QuickSwitcherEffect,
    onReveal: (RelativePath) -> Unit,
    editors: PaneEditors,
    notes: Set<RelativePath>
) {
    when (effect) {
        is QuickSwitcherEffect.OpenNote -> {
            onReveal(effect.path)
            val editor = editors.of(effect.path)
            val passage = effect.passage

            val intent = if (passage == null) {
                EditorIntent.OnFocusRequest(effect.path)
            } else {
                EditorIntent.OnRevealRequest(effect.path, passage)
            }

            editor.onIntent(intent)
        }

        is QuickSwitcherEffect.LinkNote -> {
            val link = noteLinkTo(effect.path, notes, editors)
            editors.active.onIntent(EditorIntent.OnNotePicked(link))
        }

        QuickSwitcherEffect.Dismissed -> {
            editors.active.onIntent(EditorIntent.OnPickerDismissed)
        }
    }
}

@Composable
private fun DailyNoteShortcuts(platformConventions: PlatformConventions, onIntent: (VaultTreeIntent) -> Unit) {
    WindowShortcut(platformConventions.todayShortcut) {
        onIntent(VaultTreeIntent.OnTodayClick)
    }

    WindowShortcut(platformConventions.previousDayShortcut) {
        onIntent(VaultTreeIntent.OnDayStep(-1))
    }

    WindowShortcut(platformConventions.nextDayShortcut) {
        onIntent(VaultTreeIntent.OnDayStep(1))
    }
}

@Composable
private fun QuickSwitcherShortcuts(platformConventions: PlatformConventions, onIntent: (QuickSwitcherIntent) -> Unit) {
    WindowShortcut(platformConventions.quickSwitcherShortcut) {
        onIntent(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.NOTES))
    }

    WindowShortcut(platformConventions.searchNotesShortcut) {
        onIntent(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.CONTENT))
    }
}

@Composable
internal fun FollowTagPicker(
    tagPicker: TagPickerViewModel,
    editor: EditorViewModel,
    notes: Collection<NoteEntry>
) {
    LaunchedEffect(tagPicker, notes) {
        tagPicker.onIntent(TagPickerIntent.OnTagsChange(TagRanking().byUse(notes)))
    }

    val currentEditor by rememberUpdatedState(editor)

    LaunchedEffect(tagPicker) {
        tagPicker.effects.collect { effect ->
            val intent = when (effect) {
                is TagPickerEffect.TagChosen -> {
                    EditorIntent.OnFormat(FormatAction.Tag(effect.name))
                }

                TagPickerEffect.Dismissed -> {
                    EditorIntent.OnPickerDismissed
                }
            }

            currentEditor.onIntent(intent)
        }
    }
}

@Composable
internal fun FollowTemplatePicker(
    templatePicker: TemplatePickerViewModel,
    tree: VaultTreeViewModel,
    editor: EditorViewModel,
    state: VaultTreeState
) {
    val vaultTree = state.tree
    val untitledNote = stringResource(Res.string.tree_untitled_note)

    LaunchedEffect(templatePicker, vaultTree) {
        templatePicker.onIntent(TemplatePickerIntent.OnTreeChange(vaultTree))
    }

    val currentEditor by rememberUpdatedState(editor)
    val currentUntitled by rememberUpdatedState(untitledNote)

    LaunchedEffect(templatePicker, tree) {
        templatePicker.effects.collect { effect ->
            when (effect) {
                is TemplatePickerEffect.TemplateChosen -> {
                    when (val target = effect.target) {
                        TemplateTarget.CurrentNote -> {
                            currentEditor.onIntent(EditorIntent.OnTemplateInsert(effect.template))
                        }

                        is TemplateTarget.NewNote -> {
                            tree.onIntent(
                                VaultTreeIntent.OnNoteFromTemplate(
                                    target.folder,
                                    effect.template,
                                    currentUntitled
                                )
                            )
                        }
                    }
                }

                TemplatePickerEffect.Dismissed -> {
                    currentEditor.onIntent(EditorIntent.OnPickerDismissed)
                }
            }
        }
    }
}
