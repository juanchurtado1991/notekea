package app.notekea.shell.presentation.follow

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.platform.WindowShortcut
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.viewmodel.EditorViewModel
import app.notekea.graph.presentation.model.GraphIntent
import app.notekea.resources.Res
import app.notekea.resources.tree_untitled_note
import app.notekea.search.presentation.switcher.QuickSwitcherEffect
import app.notekea.search.presentation.switcher.QuickSwitcherIntent
import app.notekea.search.presentation.switcher.QuickSwitcherMode
import app.notekea.search.presentation.switcher.QuickSwitcherViewModel
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspace.WorkspaceEffect
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceShortcuts
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.shell.presentation.workspace.sidepanel.SidePanelHost
import app.notekea.templates.presentation.TemplatePickerEffect
import app.notekea.templates.presentation.TemplatePickerIntent
import app.notekea.templates.presentation.TemplatePickerViewModel
import app.notekea.templates.presentation.TemplateTarget
import app.notekea.tree.domain.TagRanking
import app.notekea.tree.presentation.model.BookmarkIntent
import app.notekea.tree.presentation.model.VaultTreeEffect
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import app.notekea.tree.presentation.tags.TagPickerEffect
import app.notekea.tree.presentation.tags.TagPickerIntent
import app.notekea.tree.presentation.tags.TagPickerViewModel
import app.notekea.tree.presentation.viewmodel.VaultTreeViewModel
import org.jetbrains.compose.resources.stringResource

/** The window shortcuts of the workspace, and the view models following each other's effects. */
@Composable
internal fun FollowWorkspace(
    state: VaultTreeState,
    viewModels: WorkspaceViewModels,
    sidePanel: SidePanelHost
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
                    viewModels.tree.onIntent(
                        VaultTreeIntent.OnUnexpectedError
                    )
                }
            }
        }
    }
}

/**
 * The tree and the tabs follow each other: what the tree opens gets a tab, its renames and deletions move or close
 * tabs (and the editors' notes), the tabs learn the vault's files as the tree reads them, and the tree selects the
 * active tab's file. The second pane's editor closes its note when the panes merge.
 */
@Composable
private fun FollowTree(state: VaultTreeState, viewModels: WorkspaceViewModels) {
    val viewModel = viewModels.tree
    val workspaceViewModel = viewModels.workspace
    val editors = viewModels.editors
    val workspaceState by workspaceViewModel.state.collectAsState()

    LaunchedEffect(viewModel, workspaceViewModel) {
        viewModel.effects.collect { effect ->
            followTreeEffect(effect, viewModels)
        }
    }

    LaunchedEffect(state.tree, state.isLoading) {
        workspaceViewModel.onIntent(
            WorkspaceIntent.OnTreeChange(
                state.tree,
                !state.isLoading && state.loadError == null
            )
        )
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

/** What the tree did that the tabs, the editors and the template picker follow; the chat's moves too. */
internal fun followTreeEffect(effect: VaultTreeEffect, viewModels: WorkspaceViewModels) {
    val workspace = viewModels.workspace

    when (effect) {
        is VaultTreeEffect.OpenEntry -> {
            workspace.onIntent(
                WorkspaceIntent.OnOpen(
                    effect.path,
                    effect.inBackground
                )
            )
        }

        is VaultTreeEffect.EntryDeleted -> {
            workspace.onIntent(
                WorkspaceIntent.OnDeleted(effect.path)
            )
        }

        is VaultTreeEffect.EntryRenamed -> {
            workspace.onIntent(
                WorkspaceIntent.OnRenamed(effect.from, effect.to)
            )

            // The graph follows its note to its new name rather than losing its center (the bug hunt, G6).
            viewModels.graph.onIntent(
                GraphIntent.OnRenamed(effect.from, effect.to)
            )

            viewModels.editors.forEach { editor ->
                val open = editor.state.value.notePath ?: return@forEach

                if (open.isWithin(effect.from)) {
                    editor.onIntent(
                        EditorIntent.OnNoteMoved(
                            open.rebased(effect.from, effect.to)
                        )
                    )
                }
            }
        }

        is VaultTreeEffect.LinksRewritten -> {
            viewModels.editors.forEach { editor ->
                val open = editor.state.value.notePath ?: return@forEach

                if (open in effect.notes) {
                    editor.onIntent(
                        EditorIntent.OnNoteRewritten(
                            open,
                            effect.originals[open]
                        )
                    )
                }
            }
        }

        is VaultTreeEffect.ChooseTemplate -> {
            viewModels.onTemplatePicker(
                TemplatePickerIntent.OnOpen(TemplateTarget.NewNote(effect.folder))
            )
        }
    }
}

/**
 * The palette searches the tree's notes as they change. A note chosen in it opens in a tab of the active pane, and its
 * text takes the keyboard once it opens; closing the palette without choosing gives the keyboard back to the open note.
 */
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
    val currentEditors by rememberUpdatedState(editors)

    LaunchedEffect(switcher, tree) {
        switcher.effects.collect { effect ->
            followSwitcherEffect(
                effect,
                { tree.onIntent(VaultTreeIntent.OnRevealNote(it)) },
                currentEditors,
                currentNotes.keys
            )
        }
    }
}

/**
 * What the palette chose. The tree opens a chosen note a moment later, so its keyboard request goes to the editor of
 * the pane it will show in, which keeps it until the note is there.
 */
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
            val target = LinkResolver(notePaths = notes).wikiTarget(effect.path)

            val link = FormatAction.NoteLink(
                target,
                effect.path,
                editors.active.state.value.notePath
            )

            editors.active.onIntent(EditorIntent.OnNotePicked(link))
        }

        QuickSwitcherEffect.Dismissed -> {
            editors.active.onIntent(EditorIntent.OnPickerDismissed)
        }
    }
}

/**
 * `Mod+D` opens today's daily note; `Mod+Alt+←` and `Mod+Alt+→` step to the daily note before or after the open one.
 */
@Composable
private fun DailyNoteShortcuts(
    platformConventions: PlatformConventions,
    onIntent: (VaultTreeIntent) -> Unit
) {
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

/** `Mod+P` opens the palette on note names, `Mod+Shift+F` on note content, whatever has focus. */
@Composable
private fun QuickSwitcherShortcuts(
    platformConventions: PlatformConventions,
    onIntent: (QuickSwitcherIntent) -> Unit
) {
    WindowShortcut(platformConventions.quickSwitcherShortcut) {
        onIntent(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.NOTES))
    }

    WindowShortcut(platformConventions.searchNotesShortcut) {
        onIntent(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.CONTENT))
    }
}

/**
 * The tag picker searches the vault's tags as the tree reads them, the most used first. A chosen tag is written in
 * the active pane's note; closing the picker without choosing gives the keyboard back to the note.
 */
@Composable
internal fun FollowTagPicker(
    tagPicker: TagPickerViewModel,
    editor: EditorViewModel,
    notes: Collection<NoteEntry>
) {
    LaunchedEffect(tagPicker, notes) {
        tagPicker.onIntent(
            TagPickerIntent.OnTagsChange(TagRanking().byUse(notes))
        )
    }

    val currentEditor by rememberUpdatedState(editor)

    LaunchedEffect(tagPicker) {
        tagPicker.effects.collect { effect ->
            val intent = when (effect) {
                is TagPickerEffect.TagChosen -> {
                    EditorIntent.OnFormat(
                        FormatAction.Tag(effect.name)
                    )
                }

                TagPickerEffect.Dismissed -> {
                    EditorIntent.OnPickerDismissed
                }
            }

            currentEditor.onIntent(intent)
        }
    }
}

/**
 * The template picker lists the vault tree's templates as it changes. A template chosen for the open note goes into it
 * at the cursor; one chosen for a new note makes it in the tree, filled once it is named; closing the picker without
 * choosing gives the keyboard back to the note.
 */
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
                            currentEditor.onIntent(
                                EditorIntent.OnTemplateInsert(effect.template)
                            )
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
