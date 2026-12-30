package app.notekea.tree.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.TestTags
import app.notekea.core.presentation.designsystem.components.layout.NotekeaLazyScrollArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaContextMenuArea
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.menus.isContextMenuKey
import app.notekea.core.presentation.designsystem.theme.LocalReduceMotion
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.followItem
import app.notekea.core.presentation.platform.label
import app.notekea.core.presentation.platform.matches
import app.notekea.resources.Res
import app.notekea.resources.tree_new_folder
import app.notekea.resources.tree_new_note
import app.notekea.resources.tree_new_note_from_template
import app.notekea.resources.tree_untitled_folder
import app.notekea.resources.tree_untitled_note
import app.notekea.tree.domain.TreeRow
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import org.jetbrains.compose.resources.stringResource

private const val EMPTY_ROWS_BELOW = 2
private const val DROP_TINT_ALPHA = 0.18f
private const val DRAGGED_ALPHA = 0.5f

private val TREE_PADDING = PaddingValues(
    NotekeaDimensions.SpacingXs,
    NotekeaDimensions.SpacingXs,
    NotekeaDimensions.SpacingXs,
    NotekeaDimensions.TreeRowHeight * EMPTY_ROWS_BELOW
)

@Composable
internal fun TreeList(
    state: VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    val focusRequester = remember { FocusRequester() }

    var hasFocus by remember { mutableStateOf(false) }

    var menuRequest by remember { mutableStateOf<RelativePath?>(null) }

    FollowSelection(listState, state)

    LaunchedEffect(state.renaming == null) {
        if (state.renaming == null) focusRequester.requestFocus()
    }

    val currentState = rememberUpdatedState(state)

    val drag = remember { TreeDragState() }

    val stateNow = remember<() -> VaultTreeState> {
        { currentState.value }
    }

    val createItems = rememberCreateItems(currentState, onIntent)

    val input = Modifier
        .fillMaxSize()
        .treeInput(focusRequester, state, onIntent, { menuRequest = state.selectedPath }) {
            hasFocus =
                it
        }

    NotekeaContextMenuArea(
        { listOf(createItems()) },
        modifier,
        onOpenByPointer = { onIntent(VaultTreeIntent.OnSelectionClear) }
    ) {
        NotekeaLazyScrollArea(listState, Modifier.fillMaxSize().testTag(TestTags.TREE)) {
            LazyColumn(input, listState, TREE_PADDING) {
                items(
                    state.rows,
                    { it.path.value },
                    ::contentTypeOf
                ) { row ->
                    val itemModifier = if (LocalReduceMotion.current) Modifier else Modifier.animateItem()

                    val dragModifier = itemModifier.dragged(
                        row,
                        drag,
                        listState,
                        stateNow,
                        onIntent
                    )

                    Box(dragModifier) {
                        ListedEntry(
                            row,
                            state,
                            stateNow,
                            createItems,
                            hasFocus,
                            menuRequest == row.path,
                            { menuRequest = null },
                            onIntent,
                            { focusRequester.requestFocus() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.dragged(
    row: TreeRow,
    drag: TreeDragState,
    list: LazyListState,
    stateNow: () -> VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit
): Modifier = dropLook(isTarget = drag.target == row.path, isDragged = drag.dragged == row.path).treeDrag(
    row,
    { stateNow().rows },
    list,
    drag,
    { path, folder ->
        onIntent(VaultTreeIntent.OnMoveInto(path, folder))
    }
)

@Composable
private fun Modifier.dropLook(isTarget: Boolean, isDragged: Boolean): Modifier {
    val tint = MaterialTheme.colorScheme.primary.copy(DROP_TINT_ALPHA)

    return when {
        isTarget -> background(tint, MaterialTheme.shapes.small)
        isDragged -> alpha(DRAGGED_ALPHA)
        else -> this
    }
}

@Composable
private fun rememberCreateItems(
    state: State<VaultTreeState>,
    onIntent: (VaultTreeIntent) -> Unit
) = remember<@Composable () -> List<NotekeaMenuItem>>(onIntent) {
    { createMenuItems(state.value, onIntent) }
}

@Composable
private fun ListedEntry(
    row: TreeRow,
    state: VaultTreeState,
    stateNow: () -> VaultTreeState,
    createItems: @Composable () -> List<NotekeaMenuItem>,
    hasFocus: Boolean,
    isMenuRequested: Boolean,
    onMenuShown: () -> Unit,
    onIntent: (VaultTreeIntent) -> Unit,
    onFocusTree: () -> Unit
) {
    TreeEntryRow(
        row,
        stateNow,
        createItems,
        state.isChosen(row.path),
        state.holdsSelection(row),
        row.path in state.bookmarks,
        hasFocus && row.path == state.selectedPath,
        isMenuRequested,
        onMenuShown,
        onIntent,
        onFocusTree,
        state.renaming?.takeIf { it.path == row.path }
    )
}

private fun Modifier.treeInput(
    focusRequester: FocusRequester,
    state: VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit,
    onMenuRequest: () -> Unit,
    onFocusChange: (Boolean) -> Unit
): Modifier = focusRequester(focusRequester = focusRequester)
    .onFocusChanged { onFocusChange(it.hasFocus) }
    .focusable()
    .onKeyEvent {
        handleTreeKey(it, state, onIntent, onMenuRequest)
    }.pointerInput(onIntent, focusRequester) {
        detectTapGestures {
            onIntent(VaultTreeIntent.OnSelectionClear)
            focusRequester.requestFocus()
        }
    }

private fun contentTypeOf(row: TreeRow): String = if (row is TreeRow.Folder) FOLDER_ROW else NOTE_ROW

@Composable
private fun createMenuItems(state: VaultTreeState, onIntent: (VaultTreeIntent) -> Unit): List<NotekeaMenuItem> {
    val untitledNote = stringResource(Res.string.tree_untitled_note)
    val untitledFolder = stringResource(Res.string.tree_untitled_folder)

    return listOf(
        NotekeaMenuItem(
            stringResource(Res.string.tree_new_note),
            { onIntent(VaultTreeIntent.OnNewNoteClick(untitledNote)) },
            NotekeaIcons.NewNote,
            state
                .platformConventions
                .newNoteShortcut
                .label(state.platformConventions.operatingSystem)
        ),
        NotekeaMenuItem(
            stringResource(Res.string.tree_new_note_from_template),
            { onIntent(VaultTreeIntent.OnNewNoteFromTemplateClick) },
            NotekeaIcons.Template
        ),
        NotekeaMenuItem(
            stringResource(Res.string.tree_new_folder),
            { onIntent(VaultTreeIntent.OnNewFolderClick(untitledFolder)) },
            NotekeaIcons.NewFolder
        )
    )
}

@Composable
private fun FollowSelection(listState: LazyListState, state: VaultTreeState) {
    val index = state.rows.indexOfFirst { it.path == state.selectedPath }

    val reduceMotion = LocalReduceMotion.current

    LaunchedEffect(index) { listState.followItem(index, reduceMotion) }
}

private fun handleTreeKey(
    event: KeyEvent,
    state: VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit,
    onMenuRequest: () -> Unit
): Boolean {
    if (event.type != KeyEventType.KeyDown || state.renaming != null) return false
    val intent = treeIntentFor(event, state)
    val isMenuKey = event.isContextMenuKey
    if (isMenuKey && state.selectedPath != null) onMenuRequest()
    intent?.let(onIntent)
    return intent != null || isMenuKey
}

private fun treeIntentFor(event: KeyEvent, state: VaultTreeState): VaultTreeIntent? {
    val conventions = state.platformConventions

    return when {
        // Before the arrows: on macOS Cmd+Down opens, as in Finder.
        conventions.openSelectedShortcut.matches(event) && state.selectedPath != null -> {
            VaultTreeIntent.OnOpenSelected
        }

        event.key == Key.DirectionDown -> {
            VaultTreeIntent.OnSelectNext
        }

        event.key == Key.DirectionUp -> {
            VaultTreeIntent.OnSelectPrevious
        }

        event.key == Key.DirectionRight -> {
            VaultTreeIntent.OnExpandSelected
        }

        event.key == Key.DirectionLeft -> {
            VaultTreeIntent.OnCollapseSelected
        }

        conventions.renameShortcut.matches(event) -> {
            VaultTreeIntent.OnRenameRequest()
        }

        conventions.deleteShortcut.matches(event) ||
            conventions.alternateDeleteShortcut?.matches(event = event) == true -> {
            VaultTreeIntent.OnDeleteRequest()
        }

        else -> {
            null
        }
    }
}

private const val FOLDER_ROW = "folder"
private const val NOTE_ROW = "note"
