package app.notekea.feature.editor.presentation.view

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.TestTags
import app.notekea.core.designsystem.components.feedback.NotekeaSkeletonRow
import app.notekea.core.designsystem.components.markdown.TextMarks
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.preferences.domain.LineWidth
import app.notekea.core.ui.environment.LocalAppPreferences
import app.notekea.feature.editor.domain.blocks.TitleHeading
import app.notekea.feature.editor.domain.editing.TableAction
import app.notekea.feature.editor.presentation.find.FindState
import app.notekea.feature.editor.presentation.find.NoteSearch
import app.notekea.feature.editor.presentation.markdown.MarkdownStyles
import app.notekea.feature.editor.presentation.model.EditorHeaderData
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.model.EditorState
import app.notekea.feature.editor.presentation.view.EditorPageState.Companion.WINDOW_KEY
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

private const val END_KEY = "end"
private const val END_ROOM_ABOVE_FOOTER_DP = 40
private const val END_ROOM_DP = 320
private const val FOOT_END_KEY = "foot-end"
private const val HEADER_KEY = "header"

private const val ITEMS_ABOVE_BLOCKS = 2
private const val PAGE_MAX_WIDTH_DP = 1100
private val FOOT_WAIT = 2.seconds
private const val READABLE_WIDTH_DP = 720
private const val PAGE_MIN_WIDTH_DP = 760
private const val PAGE_SHARE = 0.7f
private const val SKELETON_KEY = "skeleton"
private val SKELETON_WIDTHS = listOf(0.9f, 0.75f, 0.85f, 0.6f, 0.8f, 0.4f)
internal const val TOOLBAR_KEY = "toolbar"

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

    val placeable = measurable.measure(constraints.copy(width, width))

    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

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
                .testTag(TestTags.NOTE)
                .onPlaced { page.listPlace = it }
                .selectAcrossBlocks(page)
        ) {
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
                    // A title or a property half typed is never drawn over the next note.
                    key(state.visit) {
                        EditorHeader(
                            state,
                            header,
                            platformConventions,
                            onIntent
                        )
                    }

                    Spacer(Modifier.height(NotekeaDimensions.SpacingL))
                }
            }

            if (state.isLoading) {
                item(SKELETON_KEY, SKELETON_KEY) {
                    PageItem(defaultBringIntoView) { EditorSkeleton() }
                }
            } else if (state.loadError == null) {
                // A note that failed to load has nothing to type into: what is typed is never saved.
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

@Composable
private fun rememberFooterItem(
    bringIntoView: BringIntoViewSpec
): @Composable (@Composable () -> Unit) -> Unit = remember(bringIntoView) {
    { content ->
        PageItem(
            bringIntoView,
            inset = NotekeaDimensions.SpacingXxl - NotekeaDimensions.SpacingM,
            content = content
        )
    }
}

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

        PageItem(bringIntoView, Modifier.padding(top = top)) {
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
                PageBlock(
                    page,
                    block,
                    items.textOf(page.buffer.text, block),
                    state.attachments,
                    onIntent,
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
                        onIntent(EditorIntent.OnTableEdit(TableAction.AFTER))
                    }
                }
        )
    }
}

@Composable
private fun FollowFootReveal(page: EditorPageState, isEditable: Boolean, foot: FootReveal?) {
    if (foot == null) return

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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PageItem(
    bringIntoView: BringIntoViewSpec,
    modifier: Modifier = Modifier,
    inset: Dp = NotekeaDimensions.SpacingXxl,
    content: @Composable () -> Unit
) {
    Box(modifier.fillMaxWidth(), Alignment.TopCenter) {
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
    Column(Modifier.padding(top = NotekeaDimensions.SpacingL), Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        SKELETON_WIDTHS.forEach { NotekeaSkeletonRow(it) }
    }
}

@Composable
private fun rememberTitleHidden(page: EditorPageState, title: String?): State<Boolean> = remember(page, title) {
    derivedStateOf {
        val items = page.items

        title != null &&
            items.count > 0 &&
            !items.isWindow(0) &&
            TitleHeading.isAlone(items.textOf(page.buffer.text, 0), title)
    }
}
