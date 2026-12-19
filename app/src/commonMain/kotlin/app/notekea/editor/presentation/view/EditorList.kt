package app.notekea.editor.presentation.view

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.preferences.domain.LineWidth
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaSkeletonRow
import app.notekea.core.presentation.designsystem.components.markdown.TextMarks
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.LocalAppPreferences
import app.notekea.editor.domain.TableAction
import app.notekea.editor.domain.TitleHeading
import app.notekea.editor.presentation.find.FindState
import app.notekea.editor.presentation.find.NoteSearch
import app.notekea.editor.presentation.markdown.MarkdownStyles
import app.notekea.editor.presentation.model.EditorHeaderData
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.toolbar.EditorToolbar
import app.notekea.editor.presentation.view.EditorPageState.Companion.WINDOW_KEY
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

private const val END_KEY = "end"
private const val END_ROOM_ABOVE_FOOTER_DP = 40
private const val END_ROOM_DP = 320
private const val FOOT_END_KEY = "foot-end"
private const val HEADER_KEY = "header"

// The toolbar and the header.
private const val ITEMS_ABOVE_BLOCKS = 2
private const val PAGE_MAX_WIDTH_DP = 1100
private val FOOT_WAIT = 2.seconds
private const val READABLE_WIDTH_DP = 720
private const val PAGE_MIN_WIDTH_DP = 760
private const val PAGE_SHARE = 0.7f
private const val PREVIEW_HEIGHT_DP = 520
private const val PREVIEW_WIDTH_DP = 760
private const val SKELETON_KEY = "skeleton"
private val SKELETON_WIDTHS = listOf(0.9f, 0.75f, 0.85f, 0.6f, 0.8f, 0.4f)
internal const val TOOLBAR_KEY = "toolbar"

/**
 * The page's width as the pane allows and Settings → Editor asks ([lineWidth]): wide, [PAGE_SHARE] of it between
 * [PAGE_MIN_WIDTH_DP] and [PAGE_MAX_WIDTH_DP]; readable, at most [READABLE_WIDTH_DP]; or the whole pane.
 */
private fun Modifier.readableWidth(lineWidth: LineWidth): Modifier =
    layout { measurable, constraints ->
        val wide = (constraints.maxWidth * PAGE_SHARE).roundToInt().coerceIn(
            minimumValue = PAGE_MIN_WIDTH_DP.dp.roundToPx(),
            maximumValue = PAGE_MAX_WIDTH_DP.dp.roundToPx()
        )

        val chosen = when (lineWidth) {
            LineWidth.WIDE -> wide
            LineWidth.READABLE -> READABLE_WIDTH_DP.dp.roundToPx()
            LineWidth.FULL -> constraints.maxWidth
        }

        val width = chosen.coerceAtMost(maximumValue = constraints.maxWidth)

        val placeable = measurable.measure(
            constraints = constraints.copy(minWidth = width, maxWidth = width)
        )

        layout(width = placeable.width, height = placeable.height) { placeable.place(x = 0, y = 0) }
    }

/**
 * Find's matches for the blocks drawn as they read, or null while Find is closed. The query is read when a
 * block is painted, so typing it paints the blocks again without laying them out.
 */
@Composable
private fun rememberFindMarks(find: FindState?): TextMarks? {
    val color = MarkdownStyles.findMatchColor(colorScheme = MaterialTheme.colorScheme)
    val query = rememberUpdatedState(newValue = find?.query.orEmpty())
    val search = remember { NoteSearch() }

    val marks = remember(color) {
        TextMarks(color = color) { search.matches(text = it, query = query.value) }
    }

    return marks.takeIf { find != null }
}

/**
 * The note's page as a list, so only what is in view is composed: the sticky toolbar, its header, the note's blocks
 * (drawn as they read except the ones the cursor is in, the text field [EditorWindow]; a block's place is its key,
 * having no identity of its own), then its [footer], which [foot] asks to show.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EditorList(
    state: EditorState,
    page: EditorPageState,
    header: EditorHeaderData,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier = Modifier,
    footer: NoteFooter? = null,
    foot: FootReveal? = null
) {
    val defaultBringIntoView = LocalBringIntoViewSpec.current

    FollowFootReveal(page = page, isEditable = state.isEditable, foot = foot)

    val footerItem: @Composable (@Composable () -> Unit) -> Unit = remember(defaultBringIntoView) {
        { content ->
            // Its rows have a margin of their own for the hover's color, so their text starts where the note's does.
            PageItem(
                bringIntoView = defaultBringIntoView,
                inset = NotekeaDimensions.SpacingXxl - NotekeaDimensions.SpacingM,
                content = content
            )
        }
    }

    val marks = rememberFindMarks(find = state.find)
    val title = state.notePath?.nameWithoutExtension
    val isTitleHidden = rememberTitleHidden(page = page, title = title)

    CompositionLocalProvider(LocalBringIntoViewSpec provides EditorBringIntoViewSpec) {
        LazyColumn(
            state = page.listState,
            contentPadding = PaddingValues(vertical = NotekeaDimensions.SpacingXl),
            modifier = modifier
                .fillMaxSize()
                .onPlaced { page.listPlace = it }
                .selectAcrossBlocks(page = page)
        ) {
            // The note's top line stays as the page scrolls: its folder, then the toolbar.
            stickyHeader(key = TOOLBAR_KEY, contentType = TOOLBAR_KEY) {
                PageItem(bringIntoView = defaultBringIntoView) {
                    NoteToolbar(
                        state = state,
                        page = page,
                        platformConventions = platformConventions,
                        onIntent = onIntent
                    )
                }
            }

            item(key = HEADER_KEY, contentType = HEADER_KEY) {
                PageItem(bringIntoView = defaultBringIntoView) {
                    EditorHeader(
                        state = state,
                        header = header,
                        platformConventions = platformConventions,
                        onIntent = onIntent
                    )

                    Spacer(modifier = Modifier.height(height = NotekeaDimensions.SpacingL))
                }
            }

            if (state.isLoading) {
                item(key = SKELETON_KEY, contentType = SKELETON_KEY) {
                    PageItem(bringIntoView = defaultBringIntoView) { EditorSkeleton() }
                }
            } else if (state.loadError == null) {
                // A note that failed to load has no text to draw or to type into: what is typed is never saved.
                blocks(
                    state = state,
                    page = page,
                    bringIntoView = defaultBringIntoView,
                    platformConventions = platformConventions,
                    onIntent = onIntent,
                    isTitleHidden = isTitleHidden,
                    hasFooter = footer != null,
                    marks = marks
                )

                footer?.let {
                    it.items(this, footerItem)

                    if (state.isEditable) {
                        endRoom(
                            key = FOOT_END_KEY,
                            height = END_ROOM_DP - END_ROOM_ABOVE_FOOTER_DP,
                            page = page,
                            onIntent = onIntent
                        )
                    }
                }
            }
        }
    }
}

/** The formatting toolbar, beside the note's folder; none without a note. */
@Composable
private fun NoteToolbar(
    state: EditorState,
    page: EditorPageState,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit
) {
    val path = state.notePath ?: return

    EditorToolbar(
        isSource = state.isSourceMode,
        active = page.activeFormats,
        propertyChoices = state.propertyChoices,
        platformConventions = platformConventions,
        onIntent = onIntent,
        modifier = Modifier.onSizeChanged { page.toolbarHeight = it.height.toFloat() },
        leading = {
            path
                .parent
                ?.takeUnless { it.isRoot }
                ?.let { folder ->
                    FolderPath(
                        folder = folder,
                        onClick = { onIntent(EditorIntent.OnFolderReveal) }
                    )
                }
        }
    )
}

/**
 * The note's blocks, then room below its last line (less above a footer), where a click puts the cursor at its end.
 * The first block is left out while [isTitleHidden] says it is the title's heading alone ([TitleHeading]).
 */
private fun LazyListScope.blocks(
    state: EditorState,
    page: EditorPageState,
    bringIntoView: BringIntoViewSpec,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit,
    isTitleHidden: State<Boolean>,
    hasFooter: Boolean,
    marks: TextMarks?
) {
    val items = page.items

    items(
        count = items.count,
        key = {
            if (items.isWindow(item = it)) WINDOW_KEY else items.blockOf(item = it)
        },
        contentType = { items.isWindow(item = it) }
    ) { item ->
        // Read in the item, not the list's builder: the text changes with every key.
        val firstDrawn = if (isTitleHidden.value) 1 else 0
        if (item < firstDrawn) return@items
        val block = items.blockOf(item = item)
        val top = if (item == firstDrawn) NotekeaDimensions.SpacingL else 0.dp

        PageItem(
            bringIntoView = bringIntoView,
            modifier = Modifier.padding(top = top)
        ) {
            if (items.isWindow(item = item)) {
                EditorWindowItem(
                    page = page,
                    attachments = state.attachments,
                    isSource = state.isSourceMode,
                    platformConventions = platformConventions,
                    onIntent = onIntent,
                    find = state.find,
                    marks = marks,
                    isDeck = state.isDeck
                )
            } else {
                EditorBlock(
                    text = items.textOf(text = page.buffer.text, block = block),
                    textStart = items.blocks.start(index = block),
                    attachments = state.attachments,
                    onIntent = onIntent,
                    onClick = { position, drawnHeight, isExtending ->
                        page.click(
                            block = block,
                            position = position,
                            drawnHeight = drawnHeight,
                            isExtending = isExtending
                        )
                    },
                    onCellClick = { row, column, x ->
                        page.clickCell(block = block, row = row, column = column, x = x)
                    },
                    onCardClick = { page.clickCard(block = block, start = it) },
                    isDeck = state.isDeck,
                    marks = marks
                )
            }
        }
    }

    if (state.isEditable) {
        val height = if (hasFooter) END_ROOM_ABOVE_FOOTER_DP else END_ROOM_DP
        endRoom(key = END_KEY, height = height, page = page, onIntent = onIntent)
    }
}

/** Room of the page with no text, [height] dp high, where a click puts the cursor at the note's end. */
private fun LazyListScope.endRoom(
    key: String,
    height: Int,
    page: EditorPageState,
    onIntent: (EditorIntent) -> Unit
) {
    item(key = key, contentType = END_KEY) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(height = height.dp)
                .pointerHoverIcon(icon = PointerIcon.Text)
                .pointerInput(page, onIntent) {
                    detectTapGestures {
                        page.clickAfterEnd()
                        // A table that ends the note gets a line under it to write on.
                        onIntent(EditorIntent.OnTableEdit(action = TableAction.AFTER))
                    }
                }
        )
    }
}

/**
 * Scrolls to the note's foot, the first item after its blocks and the room below them, each time [foot] asks. A note
 * just opened gets its connections a moment later, so it waits for them, but not for long: it may have none.
 */
@Composable
private fun FollowFootReveal(page: EditorPageState, isEditable: Boolean, foot: FootReveal?) {
    if (foot == null) return

    // The room below the blocks, and the one that ends the page.
    val rooms = rememberUpdatedState(newValue = if (isEditable) 1 else 0)

    LaunchedEffect(foot, page) {
        foot.onReveal {
            fun footIndex() = ITEMS_ABOVE_BLOCKS + page.items.count + rooms.value

            withTimeoutOrNull(timeout = FOOT_WAIT) {
                snapshotFlow {
                    page.listState.layoutInfo.totalItemsCount > footIndex() + rooms.value
                }.first { it }
            }

            page.listState.animateScrollToItem(index = footIndex())
        }
    }
}

/**
 * One item of the page, centred at a readable width with [inset] at its sides; what scrolls inside it does so as usual
 * ([bringIntoView]).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageItem(
    bringIntoView: BringIntoViewSpec,
    modifier: Modifier = Modifier,
    inset: Dp = NotekeaDimensions.SpacingXxl,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        val column = Modifier
            .readableWidth(lineWidth = LocalAppPreferences.current.lineWidth)
            .padding(horizontal = inset)

        Column(modifier = column) {
            CompositionLocalProvider(LocalBringIntoViewSpec provides bringIntoView) { content() }
        }
    }
}

@Composable
private fun EditorSkeleton() {
    Column(
        modifier = Modifier.padding(top = NotekeaDimensions.SpacingL),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        SKELETON_WIDTHS.forEach { NotekeaSkeletonRow(widthFraction = it) }
    }
}

/**
 * Whether the note's first block is the [title]'s heading alone and out of the cursor's way, so it is not drawn; a
 * derived state, so the blocks hear only when that changes, not every key typed.
 */
@Composable
private fun rememberTitleHidden(page: EditorPageState, title: String?): State<Boolean> =
    remember(page, title) {
        derivedStateOf {
            val items = page.items

            title != null &&
                items.count > 0 &&
                !items.isWindow(item = 0) &&
                TitleHeading.isAlone(
                    block = items.textOf(text = page.buffer.text, block = 0),
                    title = title
                )
        }
    }

@Preview
@Composable
private fun EditorListPreview() {
    val buffer = remember { EditorPreviewData.buffer() }
    val listState = rememberLazyListState()

    val page = remember(buffer, listState) {
        EditorPageState(
            buffer = buffer,
            listState = listState,
            focusRequester = FocusRequester(),
            isSource = { false }
        )
    }

    NotekeaPreviewThemes {
        Box(
            modifier = Modifier.size(width = PREVIEW_WIDTH_DP.dp, height = PREVIEW_HEIGHT_DP.dp)
        ) {
            EditorList(
                state = EditorPreviewData.state(),
                page = page,
                header = EditorHeaderData(dayNeighbors = null),
                platformConventions = EditorPreviewData.platformConventions,
                onIntent = {}
            )
        }
    }
}
