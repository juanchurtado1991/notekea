package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Constraints
import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.designsystem.components.markdown.TextMarks
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.editor.domain.editing.TableCell
import app.notekea.feature.editor.domain.editing.TableText
import app.notekea.feature.editor.presentation.attachments.AttachmentView
import app.notekea.feature.editor.presentation.find.FindState
import app.notekea.feature.editor.presentation.model.EditorIntent
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull

@Composable
internal fun EditorWindowItem(
    page: EditorPageState,
    attachments: List<AttachmentView>,
    isSource: Boolean,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit,
    isDeck: Boolean,
    find: FindState?,
    marks: TextMarks?,
    modifier: Modifier = Modifier
) {
    val mode = page.mode
    val cell = (mode as? FieldMode.InCell)?.cell
    val place = remember(page) { CellPlace() }

    val frame = if (cell == null) Modifier else cellFrame()

    KeepInCell(page)
    KeepCardSelected(page)
    ForgetTypedLine(page)

    Layout(
        {
            EditorWindow(
                page,
                platformConventions,
                onIntent,
                find = find,
                attachments = attachments,
                modifier = frame
            )

            Column {
                when {
                    mode is FieldMode.InCell -> {
                        WindowTable(
                            page,
                            mode.table,
                            mode.cell,
                            place,
                            attachments,
                            onIntent
                        )
                    }

                    mode is FieldMode.Under -> {
                        WindowBlock(
                            page,
                            mode.start,
                            attachments,
                            onIntent,
                            marks = marks,
                            isDeck = isDeck
                        )
                    }

                    mode is FieldMode.OnCard -> {
                        EditorBlockCard(
                            mode.card,
                            page.items.textOf(page.buffer.text, page.items.window.first),
                            attachments,
                            onIntent,
                            marks,
                            isSelected = page.hasFocus
                        )
                    }

                    !isSource -> {
                        WindowEmbeds(page, attachments, onIntent)
                    }
                }
            }
        },
        modifier.fillMaxWidth().clipToBounds().onPlaced { place.container = it },
        windowPolicy(
            mode !is FieldMode.Blocks,
            mode is FieldMode.OnCard,
            place,
            cell
        )
    )
}

@Composable
private fun cellFrame(): Modifier = Modifier
    .background(color = MaterialTheme.colorScheme.surface)
    .border(width = NotekeaDimensions.BorderWidth, color = MaterialTheme.colorScheme.primary)
    .padding(NotekeaDimensions.TableCellPadding)

private fun windowPolicy(
    isBlockDrawn: Boolean,
    isCard: Boolean,
    place: CellPlace,
    cell: TableCell?
) = MeasurePolicy { measurables, constraints ->
    val loose = constraints.copy(0, minHeight = 0)

    val rest = measurables[1].measure(loose)
    val rect = cell?.let { place.of(it) }

    val overCell = rect?.let {
        Constraints(
            it.width.roundToInt(),
            it.width.roundToInt(),
            it.height.roundToInt()
        )
    }

    val ownConstraints = if (isCard) loose.copy(maxHeight = 1) else loose
    val field = measurables[0].measure(overCell ?: ownConstraints)

    val fieldTop = when {
        cell != null -> rect?.top?.roundToInt() ?: 0
        isCard -> 0
        isBlockDrawn -> rest.height
        else -> 0
    }

    val height = if (cell == null && !isCard) {
        field.height + rest.height
    } else {
        max(rest.height, fieldTop + field.height)
    }

    // Until the table reports the cell's place, the field stays unseen or it would cover the table.
    val isUnseen = isCard || (cell != null && rect == null)
    val fieldAlpha = if (isUnseen) 0f else 1f

    layout(constraints.maxWidth, height) {
        rest.place(0, if (isBlockDrawn) 0 else field.height)

        field.placeWithLayer(
            rect?.left?.roundToInt() ?: 0,
            fieldTop,
            1f
        ) { alpha = fieldAlpha }
    }
}

@Composable
private fun WindowBlock(
    page: EditorPageState,
    underStart: Int,
    attachments: List<AttachmentView>,
    onIntent: (EditorIntent) -> Unit,
    isDeck: Boolean,
    marks: TextMarks?
) {
    val block = page.items.window.first

    PageBlock(
        page,
        block,
        page.buffer.text.substring(page.items.blocks.start(block), underStart - 1),
        attachments,
        onIntent,
        isDeck,
        marks
    )
}

@Composable
private fun WindowTable(
    page: EditorPageState,
    table: TableText,
    cell: TableCell,
    place: CellPlace,
    attachments: List<AttachmentView>,
    onIntent: (EditorIntent) -> Unit
) {
    val block = page.items.window.first

    val text = page.items.textOf(page.buffer.text, block)

    val blankLines = text.count { it == NEW_LINE_CHAR } - text.trimEnd().count {
        it == NEW_LINE_CHAR
    }

    val lineHeight = with(LocalDensity.current) {
        MaterialTheme.typography.bodyLarge.lineHeight
            .toDp()
    }

    TableMenuArea(onIntent) {
        EditorTable(
            text.trimEnd(),
            table.start,
            attachments,
            onIntent,
            { row, column ->
                val isEdited = cell.row == row && cell.column == column

                val press = Modifier.cellPress(true) { x ->
                    page.clickCell(block, row, column, x)
                }

                if (isEdited) {
                    press.then(place.watch(row, column))
                } else {
                    press
                }
            },
            bar = { TableBar(onIntent) }
        )
    }

    Spacer(Modifier.height(lineHeight * blankLines))
}

@Composable
private fun KeepInCell(page: EditorPageState) {
    LaunchedEffect(page) {
        snapshotFlow { page.strayCursor() }
            .filterNotNull()
            .collect {
                page.buffer.edit { selection = TextRange(it) }
            }
    }
}

@Composable
private fun KeepCardSelected(page: EditorPageState) {
    LaunchedEffect(page) {
        snapshotFlow { page.strayCardSelection() }
            .filterNotNull()
            .collect {
                page.buffer.edit { selection = it }
            }
    }
}

@Composable
private fun ForgetTypedLine(page: EditorPageState) {
    LaunchedEffect(page) {
        snapshotFlow {
            page.typedLine != null && page.writtenAt == null
        }.filter { it }
            .collect { page.typedLine = null }
    }
}
