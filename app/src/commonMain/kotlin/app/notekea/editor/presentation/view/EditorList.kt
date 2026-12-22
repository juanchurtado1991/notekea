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
private fun Modifier.readableWidth(lineWidth: LineWidth): Modifier = layout { measurable, constraints ->
    val wide = (constraints.maxWidth * PAGE_SHARE).roundToInt().coerceIn(
        PAGE_MIN_WIDTH_DP.dp.roundToPx(),
        PAGE_MAX_WIDTH_DP.dp.roundToPx()
    )

    val chosen = when (lineWidth) {
        LineWidth.WIDE -> wide
        LineWidth.READABLE -> READABLE_WIDTH_DP.dp.roundToPx()
        LineWidth.FULL -> constraints.maxWidth
    }

    val width = chosen.coerceAtMost(constraints.maxWidth)

    val placeable = measurable.measure(
        constraints.copy(width, width)
    )

    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/**
 * Find's matches for the blocks drawn as they read, or null while Find is closed. The query is read when a
 * block is painted, so typing it paints the blocks again without laying them out.
 */
@Composable
private fun rememberFindMarks(find: FindState?): TextMarks? {
    val color = MarkdownStyles.findMatchColor(MaterialTheme.colorScheme)
    val query = rememberUpdatedState(find?.query.orEmpty())
    val search = remember { NoteSearch() }

    val marks = remember(color) {
        TextMarks(color) { search.matches(it, query.value) }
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

    FollowWindow(page)
    FollowFootReveal(page, state.isEditable, foot)

    val footerItem = rememberFooterItem(defaultBringIntoView)

    val marks = rememberFindMarks(state.find)
    val title = state.notePath?.nameWithoutExtension
    val isTitleHidden = rememberTitleHidden(page, title)

    CompositionLocalProvider(LocalBringIntoViewSpec provides EditorBringIntoViewSpec) {
        LazyColumn(
            state = page.listState,
            contentPadding = PaddingValues(vertical = NotekeaDimensions.SpacingXl),
            modifier = modifier
                .fillMaxSize()
                .onPlaced { page.listPlace = it }
                .selectAcrossBlocks(page)
        ) {
            // The note's top line stays as the page scrolls: its folder, then the toolbar.
            stickyHeader(TOOLBAR_KEY, TOOLBAR_KEY) {
                PageItem(defaultBringIntoView) {
                    NoteToolbar(
                        state.isSourceMode,
                        page.activeFormats,
                        state.propertyChoices,
                        platformConventions,
                        onIntent,
                        state.notePath,
                        Modifier.onSizeChanged {
                            page.toolbarHeight = it.height.toFloat()
                        }
                    )
                }
            }

            item(HEADER_KEY, HEADER_KEY) {
                PageItem(defaultBringIntoView) {
                    EditorHeader(
                        state,
                        header,
                        platformConventions,
                        onIntent
                    )

                    Spacer(Modifier.height(NotekeaDimensions.SpacingL))
                }
            }

            if (state.isLoading) {
                item(SKELETON_KEY, SKELETON_KEY) {
                    PageItem(defaultBringIntoView) { EditorSkeleton() }
                }
            } else if (state.loadError == null) {
                // A note that failed to load has no text to draw or to type into: what is typed is never saved.
                blocks(
                    state,
                    page,
                    defaultBringIntoView,
                    platformConventions,
                    onIntent,
                    isTitleHidden,
                    footer != null,
                    marks
                )

                footer?.let {
                    it.items(this, footerItem)

                    if (state.isEditable) {
                        endRoom(
                            FOOT_END_KEY,
                            END_ROOM_DP - END_ROOM_ABOVE_FOOTER_DP,
                            page,
                            onIntent
                        )
                    }
                }
            }
        }
    }
}

/** How a footer row is placed in the page: like the note's items, its text where the note's starts. */
@Composable
private fun rememberFooterItem(
    bringIntoView: BringIntoViewSpec
): @Composable (@Composable () -> Unit) -> Unit = remember(bringIntoView) {
    { content ->
        // Its rows have a margin of their own for the hover's color, so their text starts where the note's does.
        PageItem(
            bringIntoView,
            inset = NotekeaDimensions.SpacingXxl - NotekeaDimensions.SpacingM,
            content = content
        )
    }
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
        items.count,
        {
            if (items.isWindow(it)) WINDOW_KEY else items.blockOf(it)
        },
        { items.isWindow(it) }
    ) { item ->
        // Read in the item, not the list's builder: the text changes with every key.
        val firstDrawn = if (isTitleHidden.value) 1 else 0
        if (item < firstDrawn) return@items
        val block = items.blockOf(item)
        val top = if (item == firstDrawn) NotekeaDimensions.SpacingL else 0.dp

        PageItem(
            bringIntoView,
            Modifier.padding(top = top)
        ) {
            if (items.isWindow(item)) {
                EditorWindowItem(
                    page,
                    state.attachments,
                    state.isSourceMode,
                    platformConventions,
                    onIntent,
                    find = state.find,
                    marks = marks,
                    isDeck = state.isDeck
                )
            } else {
                EditorBlock(
                    items.textOf(page.buffer.text, block),
                    items.blocks.start(block),
                    state.attachments,
                    onIntent,
                    { position, drawnHeight, isExtending ->
                        page.click(
                            block,
                            position,
                            drawnHeight,
                            isExtending
                        )
                    },
                    { row, column, x ->
                        page.clickCell(block, row, column, x)
                    },
                    state.isDeck,
                    marks
                )
            }
        }
    }

    if (state.isEditable) {
        val height = if (hasFooter) END_ROOM_ABOVE_FOOTER_DP else END_ROOM_DP
        endRoom(END_KEY, height, page, onIntent)
    }
}

/** Room of the page with no text, [height] dp high, where a click puts the cursor at the note's end. */
private fun LazyListScope.endRoom(
    key: String,
    height: Int,
    page: EditorPageState,
    onIntent: (EditorIntent) -> Unit
) {
    item(key, END_KEY) {
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(height = height.dp)
                .pointerHoverIcon(icon = PointerIcon.Text)
                .pointerInput(page, onIntent) {
                    detectTapGestures {
                        page.clickAfterEnd()
                        // A table that ends the note gets a line under it to write on.
                        onIntent(EditorIntent.OnTableEdit(TableAction.AFTER))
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
    val rooms = rememberUpdatedState(if (isEditable) 1 else 0)

    LaunchedEffect(foot, page) {
        foot.onReveal {
            fun footIndex() = ITEMS_ABOVE_BLOCKS + page.items.count + rooms.value

            withTimeoutOrNull(FOOT_WAIT) {
                snapshotFlow {
                    page.listState.layoutInfo.totalItemsCount > footIndex() + rooms.value
                }.first { it }
            }

            page.listState.animateScrollToItem(footIndex())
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
        modifier.fillMaxWidth(),
        Alignment.TopCenter
    ) {
        val column = Modifier
            .readableWidth(lineWidth = LocalAppPreferences.current.lineWidth)
            .padding(horizontal = inset)

        Column(column) {
            CompositionLocalProvider(LocalBringIntoViewSpec provides bringIntoView) { content() }
        }
    }
}

@Composable
private fun EditorSkeleton() {
    Column(
        Modifier.padding(top = NotekeaDimensions.SpacingL),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        SKELETON_WIDTHS.forEach { NotekeaSkeletonRow(it) }
    }
}

/**
 * Whether the note's first block is the [title]'s heading alone and out of the cursor's way, so it is not drawn; a
 * derived state, so the blocks hear only when that changes, not every key typed.
 */
@Composable
private fun rememberTitleHidden(page: EditorPageState, title: String?): State<Boolean> = remember(page, title) {
    derivedStateOf {
        val items = page.items

        title != null &&
            items.count > 0 &&
            !items.isWindow(0) &&
            TitleHeading.isAlone(
                items.textOf(page.buffer.text, 0),
                title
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
            buffer,
            listState,
            FocusRequester(),
            { false }
        )
    }

    NotekeaPreviewThemes {
        Box(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) {
            EditorList(
                EditorPreviewData.state(),
                page,
                EditorHeaderData(null),
                EditorPreviewData.platformConventions,
                {}
            )
        }
    }
}
