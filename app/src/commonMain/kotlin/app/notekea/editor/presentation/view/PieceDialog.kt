package app.notekea.editor.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.domain.markdown.WebAddress
import app.notekea.core.notes.domain.YouTubeLinks
import app.notekea.core.presentation.TestTags
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaFormDialog
import app.notekea.core.presentation.designsystem.components.fields.NotekeaTextField
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopUpButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.editor.domain.CodeLanguages
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.presentation.model.PieceDraft
import app.notekea.resources.Res
import app.notekea.resources.format_code_plain
import app.notekea.resources.format_web_link
import app.notekea.resources.piece_address
import app.notekea.resources.piece_address_wrong
import app.notekea.resources.piece_cancel
import app.notekea.resources.piece_code
import app.notekea.resources.piece_edit_code
import app.notekea.resources.piece_edit_link
import app.notekea.resources.piece_edit_query
import app.notekea.resources.piece_edit_title
import app.notekea.resources.piece_language
import app.notekea.resources.piece_query
import app.notekea.resources.piece_query_hint
import app.notekea.resources.piece_remove_link
import app.notekea.resources.piece_save
import app.notekea.resources.piece_text
import app.notekea.resources.piece_title
import app.notekea.resources.piece_video_address_wrong
import org.jetbrains.compose.resources.stringResource

private const val CODE_MAX_HEIGHT_DP = 360
private const val CODE_MIN_HEIGHT_DP = 160
private const val DIALOG_WIDTH_DP = 560

/**
 * Edits a code block, a query, a link or a video of the note ([draft]) without its Markdown marks: [onSave]
 * gets it as it was left, and [onNotePick] a link whose note is to be looked for. `Mod+Enter` saves from any field,
 * since Enter writes a line in code.
 */
@Composable
internal fun PieceDialog(
    draft: PieceDraft,
    onSave: (PieceContent) -> Unit,
    onNotePick: (PieceContent.Link) -> Unit,
    onRemoveLink: () -> Unit,
    onClose: () -> Unit
) {
    var content by remember(draft) { mutableStateOf(value = draft.content) }
    var isWrong by remember(draft) { mutableStateOf(value = false) }
    val focus = remember { FocusRequester() }
    val opened = draft.content as? PieceContent.Link
    val isNewLink = opened != null && draft.range == null
    val isAddressFirst = isNewLink && opened.text.isNotBlank()

    // Of the link as it was opened: an address being typed has no scheme yet, and keeps its field.
    val isNoteShown = opened?.isInVault == true

    LaunchedEffect(key1 = draft) { focus.requestFocus() }

    fun submit() {
        val saved = completed(content = content, opened = draft.content)
        isWrong = saved == null
        if (saved != null) onSave(saved)
    }

    val queryHint = stringResource(resource = Res.string.piece_query_hint)

    val explanation = queryHint.takeIf {
        content is PieceContent.Query
    }

    NotekeaFormDialog(
        title = stringResource(resource = titleOf(content = content, isNewLink = isNewLink)),
        onDismiss = onClose,
        modifier = Modifier
            .width(width = DIALOG_WIDTH_DP.dp)
            .testTag(tag = TestTags.PIECE_DIALOG)
            .onPreviewKeyEvent { event ->
                val isSubmit =
                    event.type == KeyEventType.KeyDown &&
                        event.key == Key.Enter &&
                        (event.isCtrlPressed || event.isMetaPressed)

                if (isSubmit) submit()
                isSubmit
            },
        explanation = explanation
    ) {
        PieceFields(
            content = content,
            isNoteShown = isNoteShown,
            onChange = { content = it },
            onNotePick = onNotePick,
            onSubmit = { submit() },
            isWrong = isWrong,
            isAddressFirst = isAddressFirst,
            focus = focus
        )

        PieceButtons(
            onRemoveLink = onRemoveLink.takeIf {
                opened != null && !isNewLink
            },
            onSave = { submit() },
            onClose = onClose
        )
    }
}

private fun titleOf(content: PieceContent, isNewLink: Boolean) = when (content) {
    is PieceContent.Code -> {
        Res.string.piece_edit_code
    }

    is PieceContent.Query -> {
        Res.string.piece_edit_query
    }

    is PieceContent.Link -> {
        if (isNewLink) Res.string.format_web_link else Res.string.piece_edit_link
    }

    is PieceContent.Title -> {
        Res.string.piece_edit_title
    }
}

/** [content] ready for the note, a web link's or a video's address made whole; null when that address leads nowhere. */
private fun completed(content: PieceContent, opened: PieceContent): PieceContent? {
    if (content is PieceContent.Title) {
        return WebAddress
            .completed(typed = content.address)
            ?.takeIf {
                YouTubeLinks.idOf(url = it) != null
            }
            ?.let { content.copy(address = it) }
    }

    // A link of the vault has its note chosen, and one left as it was is the note's own.
    val link = content as? PieceContent.Link ?: return content
    val before = (opened as? PieceContent.Link)?.address.orEmpty()
    val isAsItWas = before.isNotBlank() && link.address == before
    val isFinal = link.isNote || isAsItWas
    if (isFinal) return content
    val address = WebAddress.completed(typed = content.address) ?: return null
    return withAddress(link = link, address = address)
}

/** [link] to [address]: what showed its own address shows the new one. */
private fun withAddress(link: PieceContent.Link, address: String): PieceContent.Link {
    val isAlone = link.text.isNotBlank() && link.text == link.address

    return link.copy(
        text = if (isAlone) address else link.text,
        address = address
    )
}

@Composable
private fun PieceFields(
    content: PieceContent,
    isNoteShown: Boolean,
    onChange: (PieceContent) -> Unit,
    onNotePick: (PieceContent.Link) -> Unit,
    onSubmit: () -> Unit,
    isWrong: Boolean,
    isAddressFirst: Boolean,
    focus: FocusRequester
) {
    val focused = Modifier.focusRequester(focusRequester = focus)
    val first = (if (isAddressFirst) Modifier else focused).testTag(tag = TestTags.PIECE_TEXT)
    val second = (if (isAddressFirst) focused else Modifier).testTag(tag = TestTags.PIECE_DETAIL)

    when (content) {
        is PieceContent.Code -> {
            LanguageField(
                language = content.language,
                onChange = { onChange(content.copy(language = it)) },
                modifier = second
            )

            PieceField(
                label = stringResource(resource = Res.string.piece_code),
                value = content.text,
                onChange = { onChange(content.copy(text = it)) },
                modifier = first,
                isCode = true
            )
        }

        is PieceContent.Query -> {
            PieceField(
                label = stringResource(resource = Res.string.piece_query),
                value = content.text,
                onChange = { onChange(content.copy(text = it)) },
                modifier = first,
                isCode = true
            )
        }

        is PieceContent.Link -> {
            PieceField(
                label = stringResource(resource = Res.string.piece_text),
                value = content.text,
                onChange = { onChange(content.copy(text = it)) },
                modifier = first,
                onSubmit = onSubmit
            )

            if (isNoteShown) {
                NotePickField(
                    address = content.address,
                    onClick = { onNotePick(content) },
                    modifier = second
                )
            } else {
                PieceField(
                    label = stringResource(resource = Res.string.piece_address),
                    value = content.address,
                    onChange = { onChange(withAddress(link = content, address = it)) },
                    modifier = second,
                    error = stringResource(resource = Res.string.piece_address_wrong)
                        .takeIf { isWrong },
                    onSubmit = onSubmit
                )
            }
        }

        is PieceContent.Title -> {
            PieceField(
                label = stringResource(resource = Res.string.piece_title),
                value = content.title,
                onChange = { onChange(content.copy(title = it)) },
                modifier = first,
                onSubmit = onSubmit
            )

            PieceField(
                label = stringResource(resource = Res.string.piece_address),
                value = content.address,
                onChange = { onChange(content.copy(address = it)) },
                modifier = second,
                error = stringResource(resource = Res.string.piece_video_address_wrong)
                    .takeIf { isWrong },
                onSubmit = onSubmit
            )
        }
    }
}

/** The language of a code block, chosen from a menu; one the menu does not offer stays in it, as the note has it. */
@Composable
private fun LanguageField(language: String, onChange: (String) -> Unit, modifier: Modifier) {
    val label = stringResource(resource = Res.string.piece_language)
    val plain = stringResource(resource = Res.string.format_code_plain)
    val current = CodeLanguages.nameOf(fence = language)
    val offered = listOf(plain to "") + CodeLanguages.BY_NAME
    val isOffered = language.isEmpty() || current != language
    val choices = if (isOffered) offered else listOf(language to language) + offered

    Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        NotekeaPopUpButton(
            choice = current.ifEmpty { plain },
            choices = choices.map { (name, fence) ->
                NotekeaMenuItem(
                    label = name,
                    onClick = { onChange(fence) },
                    isChecked = name == current.ifEmpty { plain }
                )
            },
            label = label,
            modifier = modifier
        )
    }
}

@Composable
private fun PieceField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier,
    error: String? = null,
    isCode: Boolean = false,
    onSubmit: (() -> Unit)? = null
) {
    val height = if (isCode) {
        Modifier.heightIn(min = CODE_MIN_HEIGHT_DP.dp, max = CODE_MAX_HEIGHT_DP.dp)
    } else {
        Modifier
    }

    Column(verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        NotekeaTextField(
            value = value,
            onValueChange = onChange,
            modifier = modifier
                .fillMaxWidth()
                .then(other = height)
                .semantics { contentDescription = label },
            singleLine = !isCode,
            errorText = error,
            isCode = isCode,
            onSubmit = onSubmit
        )
    }
}

@Composable
private fun PieceButtons(onSave: () -> Unit, onClose: () -> Unit, onRemoveLink: (() -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS)
    ) {
        onRemoveLink?.let {
            NotekeaButton(
                text = stringResource(resource = Res.string.piece_remove_link),
                onClick = it,
                style = NotekeaButtonStyle.SECONDARY
            )
        }

        Spacer(modifier = Modifier.weight(weight = 1f))

        NotekeaButton(
            text = stringResource(resource = Res.string.piece_cancel),
            onClick = onClose,
            style = NotekeaButtonStyle.SECONDARY
        )

        NotekeaButton(text = stringResource(resource = Res.string.piece_save), onClick = onSave)
    }
}

@Preview
@Composable
private fun PieceDialogPreview() {
    NotekeaPreviewThemes {
        PieceDialog(
            draft = PieceDraft(
                content = PieceContent.Code(language = "kotlin", text = "val servings = 6")
            ),
            onSave = {},
            onNotePick = {},
            onRemoveLink = {},
            onClose = {}
        )
    }
}
