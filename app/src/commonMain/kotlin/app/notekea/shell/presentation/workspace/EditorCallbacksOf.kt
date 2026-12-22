package app.notekea.shell.presentation.workspace

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.platform.WindowDialog
import app.notekea.editor.presentation.EditorCallbacks
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.graph.presentation.model.GraphIntent
import app.notekea.search.presentation.switcher.QuickSwitcherIntent
import app.notekea.search.presentation.switcher.QuickSwitcherMode
import app.notekea.search.presentation.switcher.QuickSwitcherPurpose
import app.notekea.templates.presentation.TemplatePickerIntent
import app.notekea.templates.presentation.TemplateTarget
import app.notekea.tree.presentation.model.BookmarkIntent
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.tags.TagPickerIntent

/**
 * What the editor of [pane], on the note at [path], asks of the tree, the tabs, the pickers, the other editor and the
 * window's dialogs ([onDialog]).
 */
internal fun editorCallbacksOf(
    viewModels: WorkspaceViewModels,
    pane: Int,
    path: RelativePath,
    onDialog: (WindowDialog) -> Unit
): EditorCallbacks {
    val tree = viewModels.tree
    val workspace = viewModels.workspace

    fun onRenamed(effect: EditorEffect.Renamed) {
        tree.onIntent(
            VaultTreeIntent.OnEntryRenamed(
                effect.from,
                effect.to,
                effect.links
            )
        )

        workspace.onIntent(
            WorkspaceIntent.OnRenamed(effect.from, effect.to)
        )

        viewModels.graph.onIntent(
            GraphIntent.OnRenamed(effect.from, effect.to)
        )
    }

    return EditorCallbacks(
        { onRenamed(it) },
        { workspace.onIntent(WorkspaceIntent.OnDeleted(path)) },
        {
            tree.onIntent(
                VaultTreeIntent.OnFollowLink(
                    it.source,
                    it.target,
                    it.kind,
                    it.inBackground
                )
            )
        },
        { workspace.onIntent(WorkspaceIntent.OnOpen(it)) },
        { tag ->
            viewModels.onSwitcher(
                QuickSwitcherIntent.OnOpen(
                    QuickSwitcherMode.CONTENT,
                    TAG_MARK + tag
                )
            )
        },
        {
            viewModels.onSwitcher(
                QuickSwitcherIntent.OnOpen(
                    QuickSwitcherMode.NOTES,
                    purpose = QuickSwitcherPurpose.LINK
                )
            )
        },
        { query -> viewModels.onTagPicker(TagPickerIntent.OnOpen(query)) },
        onBookmarkToggle = { tree.onIntent(BookmarkIntent.OnToggle(it)) },
        onRequestTemplate = {
            viewModels.onTemplatePicker(
                TemplatePickerIntent.OnOpen(TemplateTarget.CurrentNote)
            )
        },
        onPropertySettings = { onDialog(WindowDialog.PROPERTIES) },
        onDayStep = { tree.onIntent(VaultTreeIntent.OnDayStep(it)) },
        onRevealFolder = { tree.onIntent(VaultTreeIntent.OnRevealInTree(it)) },
        onUnsavedKept = {
            tree.onIntent(
                VaultTreeIntent.OnUnsavedKept(it.note, it.copy)
            )
        },
        onBeforeOpen = {
            saveInOtherEditors(
                it,
                viewModels.editors[pane],
                viewModels.editors
            )
        }
    )
}

private const val TAG_MARK = "#"
