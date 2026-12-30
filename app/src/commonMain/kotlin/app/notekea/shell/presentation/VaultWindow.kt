package app.notekea.shell.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NoteLooks
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.ui.shortcuts.WindowShortcut
import app.notekea.feature.ai.presentation.download.ModelDownloadViewModel
import app.notekea.feature.cards.presentation.StudyViewModel
import app.notekea.feature.charts.presentation.ChartsViewModel
import app.notekea.feature.chat.presentation.viewmodel.ChatViewModel
import app.notekea.feature.clips.presentation.ClipIntent
import app.notekea.feature.clips.presentation.ClipViewModel
import app.notekea.feature.connections.presentation.mentions.NoteMentionsViewModel
import app.notekea.feature.connections.presentation.related.RelatedNotesViewModel
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.view.NoteFooter
import app.notekea.feature.editor.presentation.viewmodel.EditorViewModel
import app.notekea.feature.graph.presentation.viewmodel.GraphViewModel
import app.notekea.feature.meetings.presentation.MeetingsViewModel
import app.notekea.feature.query.presentation.viewmodel.QueryViewModel
import app.notekea.feature.search.presentation.index.SearchIndexIntent
import app.notekea.feature.search.presentation.index.SearchIndexNotice
import app.notekea.feature.search.presentation.index.SearchIndexViewModel
import app.notekea.feature.search.presentation.switcher.QuickSwitcherContent
import app.notekea.feature.search.presentation.switcher.QuickSwitcherIntent
import app.notekea.feature.search.presentation.switcher.QuickSwitcherViewModel
import app.notekea.feature.suggestions.presentation.SuggestionsViewModel
import app.notekea.feature.sync.presentation.SyncStatusViewModel
import app.notekea.feature.tasks.presentation.TasksViewModel
import app.notekea.feature.templates.presentation.TemplatePickerContent
import app.notekea.feature.templates.presentation.TemplatePickerIntent
import app.notekea.feature.templates.presentation.TemplatePickerViewModel
import app.notekea.feature.templates.presentation.TemplateTarget
import app.notekea.feature.tree.presentation.model.VaultTreeState
import app.notekea.feature.tree.presentation.tags.TagPickerContent
import app.notekea.feature.tree.presentation.tags.TagPickerViewModel
import app.notekea.feature.tree.presentation.viewmodel.VaultTreeViewModel
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.follow.FollowAssistants
import app.notekea.shell.presentation.follow.FollowConnections
import app.notekea.shell.presentation.follow.FollowQuickSwitcher
import app.notekea.shell.presentation.follow.FollowTagPicker
import app.notekea.shell.presentation.follow.FollowTemplatePicker
import app.notekea.shell.presentation.follow.FollowWorkspace
import app.notekea.shell.presentation.follow.SyncConflictsOf
import app.notekea.shell.presentation.follow.VaultStatusOf
import app.notekea.shell.presentation.follow.WithVaultLocals
import app.notekea.shell.presentation.follow.chatSidePanel
import app.notekea.shell.presentation.follow.connectionsFooter
import app.notekea.shell.presentation.tabs.FollowTools
import app.notekea.shell.presentation.tabs.TabKind
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspace.VaultWorkspace
import app.notekea.shell.presentation.workspace.WorkspaceState
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.shell.presentation.workspace.sidepanel.SidePanelHost
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val NOTICE_MAX_WIDTH_DP = 640

@Composable
fun VaultWindow(
    vaultPath: String,
    vaultName: String,
    onSwitchVault: () -> Unit,
    modifier: Modifier = Modifier,
    onActiveTabChange: (String?) -> Unit = {}
) {
    val tree: VaultTreeViewModel = vaultViewModel(vaultPath)
    val switcher: QuickSwitcherViewModel = vaultViewModel(vaultPath)
    val tagPicker: TagPickerViewModel = vaultViewModel(vaultPath)
    val templatePicker: TemplatePickerViewModel = vaultViewModel(vaultPath)
    val palettes = remember(switcher, tagPicker, templatePicker) { Palettes(switcher, tagPicker, templatePicker) }
    val searchIndex: SearchIndexViewModel = vaultViewModel(vaultPath)
    val related: RelatedNotesViewModel = vaultViewModel(vaultPath)
    val mentions: NoteMentionsViewModel = vaultViewModel(vaultPath)
    val chat: ChatViewModel = vaultViewModel(vaultPath)
    val modelDownload: ModelDownloadViewModel = vaultViewModel(vaultPath)
    val sync: SyncStatusViewModel = vaultViewModel(vaultPath)
    val clip: ClipViewModel = vaultViewModel(vaultPath)
    val viewModels = workspaceViewModels(vaultPath, tree, palettes, clip)

    val state by tree.state.collectAsState()
    val workspaceState by viewModels.workspace.state.collectAsState()
    val sidePanel = remember(viewModels, chat) { chatSidePanel(viewModels.workspace, chat) }
    val footer = rememberFooter(related, mentions, viewModels.editors, state)

    FollowVault(
        state,
        workspaceState,
        viewModels,
        sidePanel,
        chat,
        searchIndex,
        onActiveTabChange
    )

    FollowAssistants(chat, clip, state, viewModels, searchIndex)

    Box(modifier) {
        WithVaultLocals(rememberNoteLooks(state), clip, chat, viewModels) {
            VaultWorkspace(
                state,
                workspaceState,
                vaultName,
                viewModels,
                sidePanel,
                onSwitchVault,
                footer,
                { VaultStatusOf(sync, searchIndex, modelDownload) },
                { SyncConflictsOf(sync) }
            )
        }

        IndexFollower(
            state,
            viewModels,
            searchIndex,
            related,
            mentions,
            switcher
        )

        Pickers(
            state,
            workspaceState,
            tree,
            viewModels.editors,
            palettes
        )
    }
}

@Composable
private fun workspaceViewModels(
    vaultPath: String,
    tree: VaultTreeViewModel,
    palettes: Palettes,
    clip: ClipViewModel
): WorkspaceViewModels {
    val graph: GraphViewModel = vaultViewModel(vaultPath)
    val query: QueryViewModel = vaultViewModel(vaultPath)
    val tasks: TasksViewModel = vaultViewModel(vaultPath)
    val study: StudyViewModel = vaultViewModel(vaultPath)
    val suggestions: SuggestionsViewModel = vaultViewModel(vaultPath)
    val charts: ChartsViewModel = vaultViewModel(vaultPath)
    val meetings: MeetingsViewModel = vaultViewModel(vaultPath)
    val workspace: WorkspaceViewModel = vaultViewModel(vaultPath)
    val editors: List<EditorViewModel> = List(Workspace.MAX_PANES) { vaultViewModel(vaultPath, it) }

    return remember(workspace) {
        WorkspaceViewModels(
            graph,
            query,
            tasks,
            study,
            suggestions,
            charts,
            meetings,
            tree,
            PaneEditors(workspace, editors),
            palettes::onSwitcher,
            palettes::onTags,
            palettes::onTemplates,
            { clip.onIntent(ClipIntent.OnOpen) }
        )
    }
}

/** One per vault, and one per editor [pane] of a vault. */
@Composable
private inline fun <reified T : ViewModel> vaultViewModel(
    vaultPath: String,
    pane: Int = 0
): T = koinViewModel(key = vaultViewModelKey<T>(vaultPath, pane)) {
    parametersOf(vaultPath)
}

internal inline fun <reified T : ViewModel> vaultViewModelKey(
    vaultPath: String,
    pane: Int = 0
): String = "${T::class.simpleName}:$pane:$vaultPath"

@Composable
private fun rememberNoteLooks(state: VaultTreeState): NoteLooks = remember(state.dailyFolder, state.templatesFolder) {
    NoteLooks(state.dailyFolder, state.templatesFolder)
}

@Composable
private fun FollowActiveTab(name: String?, onChange: (String?) -> Unit) {
    val currentOnChange by rememberUpdatedState(onChange)

    LaunchedEffect(name) { currentOnChange(name) }

    DisposableEffect(Unit) {
        onDispose { currentOnChange(null) }
    }
}

@Composable
private fun rememberFooter(
    related: RelatedNotesViewModel,
    mentions: NoteMentionsViewModel,
    editors: PaneEditors,
    tree: VaultTreeState
): NoteFooter {
    val currentNotes by rememberUpdatedState(tree.tree.notes.keys)

    val states = related.state.collectAsState() to mentions.state.collectAsState()

    return remember(related, mentions, editors) {
        connectionsFooter(related, mentions, states, editors) { currentNotes }
    }
}

@Composable
private fun BoxScope.IndexFollower(
    tree: VaultTreeState,
    viewModels: WorkspaceViewModels,
    viewModel: SearchIndexViewModel,
    related: RelatedNotesViewModel,
    mentions: NoteMentionsViewModel,
    switcher: QuickSwitcherViewModel
) {
    val state by viewModel.state.collectAsState()

    val tabs by viewModels.workspace.state.collectAsState()

    LaunchedEffect(switcher, state.isReady) {
        switcher.onIntent(QuickSwitcherIntent.OnIndexChange(state.isReady))
    }

    FollowConnections(
        tree,
        viewModels.editors.all[tabs.workspace.activePane],
        state.isReady,
        related,
        mentions
    )

    LaunchedEffect(tree.tree, tree.isLoading) {
        val notes = tree.tree.readable.map { it.file }

        viewModel.onIntent(SearchIndexIntent.OnNotesChange(notes, tree.isLoaded))
    }

    if (!state.showsNotice) return

    SearchIndexNotice(
        viewModel::onIntent,
        Modifier
            .align(alignment = Alignment.TopCenter)
            .padding(all = NotekeaDimensions.SpacingL)
            .widthIn(max = NOTICE_MAX_WIDTH_DP.dp)
    )
}

@Composable
private fun FollowVault(
    state: VaultTreeState,
    workspaceState: WorkspaceState,
    viewModels: WorkspaceViewModels,
    sidePanel: SidePanelHost,
    chat: ChatViewModel,
    searchIndex: SearchIndexViewModel,
    onActiveTabChange: (String?) -> Unit
) {
    FollowWorkspace(state, viewModels, sidePanel, chat)
    FollowActiveTab(workspaceState.activeTabName, onActiveTabChange)
    FollowTools(viewModels, state, searchIndex)
}

@Composable
private fun Pickers(
    state: VaultTreeState,
    workspaceState: WorkspaceState,
    tree: VaultTreeViewModel,
    editors: PaneEditors,
    palettes: Palettes
) {
    val editor = editors.active

    FollowQuickSwitcher(
        palettes.switcher,
        tree,
        editors,
        state.tree.notes
    )

    FollowTagPicker(palettes.tags, editor, state.tree.notes.values)

    FollowTemplatePicker(
        palettes.templates,
        tree,
        editor,
        state
    )

    TemplateShortcut(
        state.platformConventions,
        workspaceState,
        editor,
        palettes::onTemplates
    )

    val switcherState by palettes.switcher.state.collectAsState()
    val tagPickerState by palettes.tags.state.collectAsState()
    val templatePickerState by palettes.templates.state.collectAsState()

    QuickSwitcherContent(switcherState, palettes::onSwitcher)

    TagPickerContent(tagPickerState, palettes::onTags)

    TemplatePickerContent(
        templatePickerState,
        state.platformConventions,
        palettes::onTemplates
    )
}

@Composable
private fun TemplateShortcut(
    platformConventions: PlatformConventions,
    workspaceState: WorkspaceState,
    editor: EditorViewModel,
    onTemplatePicker: (TemplatePickerIntent) -> Unit
) {
    val currentState by rememberUpdatedState(workspaceState)
    val currentEditor by rememberUpdatedState(editor)

    WindowShortcut(platformConventions.templateShortcut) {
        val active = currentState.workspace.activePath

        val kind = active?.let { currentState.kindOf(it) }

        if (kind == TabKind.NOTE) {
            currentEditor.onIntent(EditorIntent.OnTemplateRequest)
        } else {
            val folder = if (kind == TabKind.FOLDER) active else active?.parent

            onTemplatePicker(TemplatePickerIntent.OnOpen(TemplateTarget.NewNote(folder ?: RelativePath.ROOT)))
        }
    }
}
