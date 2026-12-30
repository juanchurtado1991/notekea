package app.notekea.feature.editor.presentation.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setSelection
import androidx.compose.ui.semantics.setText
import androidx.compose.ui.semantics.textSelectionRange
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import app.notekea.core.common.StringPatterns.NEW_LINE
import app.notekea.core.common.StringPatterns.WINDOWS_NEW_LINE
import app.notekea.core.designsystem.components.markdown.calloutColor
import app.notekea.core.designsystem.platform.LocalLinkOpening
import app.notekea.core.designsystem.theme.LocalNotekeaCodeTextStyle
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.editor.presentation.attachments.AttachmentView
import app.notekea.feature.editor.presentation.find.FindState
import app.notekea.feature.editor.presentation.markdown.CardInput
import app.notekea.feature.editor.presentation.markdown.CellInput
import app.notekea.feature.editor.presentation.markdown.KeepInWindow
import app.notekea.feature.editor.presentation.markdown.KeepMarks
import app.notekea.feature.editor.presentation.markdown.MarkdownOutputTransformation
import app.notekea.feature.editor.presentation.markdown.MarkdownStyles
import app.notekea.feature.editor.presentation.markdown.OnlyNewLines
import app.notekea.feature.editor.presentation.markdown.TypedLine
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.reading.ReadLink
import app.notekea.feature.editor.presentation.reading.ReadingView
import app.notekea.feature.editor.presentation.reading.openLink
import app.notekea.feature.editor.presentation.toolbar.formatActions
import app.notekea.resources.Res
import app.notekea.resources.editor_body_label
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource

@Composable
private fun rememberHighlighting(page: EditorPageState, find: FindState?): MarkdownOutputTransformation {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val codeFontFamily = LocalNotekeaCodeTextStyle.current.fontFamily
    val currentFind = rememberUpdatedState(find)

    return remember(page, colors, typography, codeFontFamily) {
        MarkdownOutputTransformation(
            MarkdownStyles.from(
                colors,
                typography,
                codeFontFamily
            ),
            { page.shown },
            { calloutColor(it, colors) },
            { currentFind.value }
        )
    }
}

@Composable
internal fun EditorWindow(
    page: EditorPageState,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit,
    attachments: List<AttachmentView>,
    find: FindState?,
    modifier: Modifier = Modifier
) {
    val label = stringResource(Res.string.editor_body_label)
    val formats = formatActions()

    val keys = remember(page, platformConventions, formats, onIntent) {
        EditorKeys(
            page,
            platformConventions,
            formats,
            onIntent
        )
    }

    val currentAttachments by rememberUpdatedState(attachments)
    val currentOpenOutside by rememberUpdatedState(LocalLinkOpening.current)
    val currentOnIntent by rememberUpdatedState(onIntent)
    var isOverLink by remember(page) { mutableStateOf(false) }

    // While a click is pending the cursor sits at the block's start for a frame, so it is hidden.
    val isOnItsWay = page.placement != null
    val cursorColor = if (isOnItsWay) Color.Transparent else MaterialTheme.colorScheme.primary

    KeepComposed(page)
    PlaceClick(page)

    BasicTextField(
        page.buffer,
        inputTransformation = remember(page) { fieldInput(page) },
        modifier = modifier
            .cursorInView(page = page)
            .fillMaxWidth()
            .linkClicks(
                page = page,
                onLink = {
                    if (it is ReadLink.External) {
                        currentOpenOutside(it.uri)
                    } else {
                        openLink(
                            it,
                            currentAttachments,
                            currentOnIntent
                        )
                    }
                }
            ).linkHovers(page = page, onOverLink = { isOverLink = it })
            .linkHand(isOverLink = isOverLink)
            .onPlaced { page.fieldPlace = it }
            .wholeNote(buffer = page.buffer, label = label)
            .focusRequester(focusRequester = page.focusRequester)
            .onPreviewKeyEvent(onPreviewKeyEvent = keys::onKey)
            .onFocusChanged {
                if (page.hasFocus && !it.isFocused) onIntent(EditorIntent.OnFocusLost)
                page.hasFocus = it.isFocused
            },
        // Ligatures would turn typed characters into other glyphs, such as `->` into an arrow.
        textStyle = MaterialTheme.typography.bodyLarge.copy(
            MaterialTheme.colorScheme.onSurface,
            fontFeatureSettings = NO_LIGATURES
        ),
        cursorBrush = SolidColor(cursorColor),
        onTextLayout = { getResult -> page.layout = getResult },
        outputTransformation = rememberHighlighting(page, find),
        decorator = remember(page, onIntent) { decoratorOf(page, onIntent) }
    )
}

@Composable
internal fun WindowEmbeds(
    page: EditorPageState,
    attachments: List<AttachmentView>,
    onIntent: (EditorIntent) -> Unit
) {
    val shown = page.items.shown

    ReadingView(
        page.buffer.text.substring(shown.min, shown.max),
        attachments,
        onIntent,
        Modifier.padding(top = NotekeaDimensions.SpacingM),
        isSelectable = false,
        isTextShown = false,
        textStart = shown.min
    )
}

private fun Modifier.wholeNote(buffer: TextFieldState, label: String): Modifier = semantics {
    contentDescription = label
    editableText = AnnotatedString(buffer.text.toString())
    textSelectionRange = buffer.selection

    setSelection { start, end, _ ->
        val length = buffer.text.length

        buffer.edit {
            selection = TextRange(start.coerceIn(0, length), end.coerceIn(0, length))
        }

        true
    }

    setText { text ->
        buffer.edit {
            replace(
                0,
                length,
                text.text.replace(WINDOWS_NEW_LINE, NEW_LINE)
            )
        }

        true
    }
}

@Composable
private fun KeepComposed(page: EditorPageState) {
    val pinnable = LocalPinnableContainer.current

    DisposableEffect(page, pinnable) {
        val pin = pinnable?.pin()

        onDispose {
            pin?.release()
            page.layout = { null }
            page.fieldPlace = null
            page.textPlace = null
        }
    }
}

@Composable
private fun PlaceClick(page: EditorPageState) {
    val waiting = page.placement

    LaunchedEffect(page, waiting) {
        if (waiting == null) return@LaunchedEffect
        val layout = snapshotFlow { page.currentLayout() }.filterNotNull().first()
        page.place(waiting, layout)
        page.focusRequester.requestFocus()
    }
}

private fun fieldInput(page: EditorPageState): InputTransformation = OnlyNewLines
    .then(next = KeepInWindow { page.mode.range })
    .then(next = CardInput { (page.mode as? FieldMode.OnCard)?.card })
    .then(next = KeepMarks { page.shown })
    .then(
        next = CellInput {
            page.mode is FieldMode.InCell
        }
    ).then(TypedLine { page.typedLine = it })
