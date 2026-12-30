package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import app.notekea.core.designsystem.components.markdown.LocalMarkdownTableCells
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.feature.editor.presentation.attachments.AttachmentView
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.reading.ReadingView

@Composable
internal fun EditorTable(
    text: String,
    textStart: Int,
    attachments: List<AttachmentView>,
    onIntent: (EditorIntent) -> Unit,
    cells: (row: Int, column: Int) -> Modifier,
    modifier: Modifier = Modifier,
    bar: @Composable () -> Unit = {}
) {
    Column(modifier) {
        Box(Modifier.height(NotekeaDimensions.CompactControlSize)) { bar() }

        CompositionLocalProvider(LocalMarkdownTableCells provides cells) {
            ReadingView(
                text,
                attachments,
                onIntent,
                isSelectable = false,
                textStart = textStart
            )
        }
    }
}

internal fun Modifier.cellPress(isMenuKept: Boolean, onPress: (x: Float) -> Unit): Modifier = pointerInput(isMenuKept) {
    awaitEachGesture {
        val down = awaitFirstDown()
        val isForMenu = isMenuKept && currentEvent.buttons.isSecondaryPressed
        onPress(down.position.x - NotekeaDimensions.TableCellPadding.toPx())
        if (!isForMenu) down.consume()
    }
}
