package app.notekea.shell.presentation.workspace

import app.notekea.core.common.files.RelativePath
import app.notekea.core.ui.window.WindowDialog
import app.notekea.feature.editor.presentation.EditorCallbacks
import app.notekea.feature.search.presentation.switcher.QuickSwitcherIntent
import app.notekea.feature.search.presentation.switcher.QuickSwitcherMode
import app.notekea.feature.search.presentation.switcher.QuickSwitcherPurpose
import app.notekea.feature.templates.presentation.TemplatePickerIntent
import app.notekea.feature.templates.presentation.TemplateTarget
import app.notekea.feature.tree.presentation.model.BookmarkIntent
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import app.notekea.feature.tree.presentation.tags.TagPickerIntent

internal fun editorCallbacksOf(
    viewModels: WorkspaceViewModels,
    pane: Int,
    path: RelativePath,
    onDialog: (WindowDialog) -> Unit
): EditorCallbacks {
    val tree = viewModels.tree
    val workspace = viewModels.workspace

    return EditorCallbacks(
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
            viewModels.onSwitcher(QuickSwitcherIntent.OnOpen(QuickSwitcherMode.CONTENT, TAG_MARK + tag))
        },
        {
            viewModels.onSwitcher(
                QuickSwitcherIntent.OnOpen(QuickSwitcherMode.NOTES, purpose = QuickSwitcherPurpose.LINK)
            )
        },
        { query -> viewModels.onTagPicker(TagPickerIntent.OnOpen(query)) },
        onBookmarkToggle = { tree.onIntent(BookmarkIntent.OnToggle(it)) },
        onRequestTemplate = {
            viewModels.onTemplatePicker(TemplatePickerIntent.OnOpen(TemplateTarget.CurrentNote))
        },
        onPropertySettings = { onDialog(WindowDialog.PROPERTIES) },
        onDayStep = { tree.onIntent(VaultTreeIntent.OnDayStep(it)) },
        onRevealFolder = { tree.onIntent(VaultTreeIntent.OnRevealInTree(it)) },
        onBeforeOpen = {
            saveInOtherEditors(
                it,
                viewModels.editors.all[pane],
                viewModels.editors.all
            )
        }
    )
}

private const val TAG_MARK = "#"
