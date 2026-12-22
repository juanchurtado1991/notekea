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
    var content by remember(draft) { mutableStateOf(draft.content) }
    var isWrong by remember(draft) { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val opened = draft.content as? PieceContent.Link
    val isNewLink = opened != null && draft.range == null
    val isAddressFirst = isNewLink && opened.text.isNotBlank()

    // Of the link as it was opened: an address being typed has no scheme yet, and keeps its field.
    val isNoteShown = opened?.isInVault == true

    LaunchedEffect(draft) { focus.requestFocus() }

    fun submit() {
        val saved = completed(content, draft.content)
        isWrong = saved == null
        if (saved != null) onSave(saved)
    }

    val queryHint = stringResource(Res.string.piece_query_hint)

    val explanation = queryHint.takeIf {
        content is PieceContent.Query
    }

    NotekeaFormDialog(
        stringResource(titleOf(content, isNewLink)),
        onClose,
        Modifier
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
        explanation
    ) {
        PieceFields(
            content,
            isNoteShown,
            { content = it },
            onNotePick,
            { submit() },
            isWrong,
            isAddressFirst,
            focus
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
            .completed(content.address)
            ?.takeIf {
                YouTubeLinks.idOf(url = it) != null
            }?.let { content.copy(address = it) }
    }

    // A link of the vault has its note chosen, and one left as it was is the note's own.
    val link = content as? PieceContent.Link ?: return content
    val before = (opened as? PieceContent.Link)?.address.orEmpty()
    val isAsItWas = before.isNotBlank() && link.address == before
    val isFinal = link.isNote || isAsItWas
    if (isFinal) return content
    val address = WebAddress.completed(content.address) ?: return null
    return withAddress(link, address)
}

/** [link] to [address]: what showed its own address shows the new one. */
private fun withAddress(link: PieceContent.Link, address: String): PieceContent.Link {
    val isAlone = link.text.isNotBlank() && link.text == link.address

    return link.copy(
        if (isAlone) address else link.text,
        address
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
    val focused = Modifier.focusRequester(focus)
    val first = (if (isAddressFirst) Modifier else focused).testTag(TestTags.PIECE_TEXT)
    val second = (if (isAddressFirst) focused else Modifier).testTag(TestTags.PIECE_DETAIL)

    when (content) {
        is PieceContent.Code -> {
            LanguageField(
                content.language,
                { onChange(content.copy(it)) },
                second
            )

            PieceField(
                stringResource(Res.string.piece_code),
                content.text,
                { onChange(content.copy(text = it)) },
                first,
                isCode = true
            )
        }

        is PieceContent.Query -> {
            PieceField(
                stringResource(Res.string.piece_query),
                content.text,
                { onChange(content.copy(it)) },
                first,
                isCode = true
            )
        }

        is PieceContent.Link -> {
            PieceField(
                stringResource(Res.string.piece_text),
                content.text,
                { onChange(content.copy(it)) },
                first,
                onSubmit = onSubmit
            )

            if (isNoteShown) {
                NotePickField(
                    content.address,
                    { onNotePick(content) },
                    second
                )
            } else {
                PieceField(
                    stringResource(Res.string.piece_address),
                    content.address,
                    { onChange(withAddress(content, it)) },
                    second,
                    stringResource(resource = Res.string.piece_address_wrong)
                        .takeIf { isWrong },
                    onSubmit = onSubmit
                )
            }
        }

        is PieceContent.Title -> {
            PieceField(
                stringResource(Res.string.piece_title),
                content.title,
                { onChange(content.copy(it)) },
                first,
                onSubmit = onSubmit
            )

            PieceField(
                stringResource(Res.string.piece_address),
                content.address,
                { onChange(content.copy(address = it)) },
                second,
                stringResource(resource = Res.string.piece_video_address_wrong)
                    .takeIf { isWrong },
                onSubmit = onSubmit
            )
        }
    }
}

/** The language of a code block, chosen from a menu; one the menu does not offer stays in it, as the note has it. */
@Composable
private fun LanguageField(language: String, onChange: (String) -> Unit, modifier: Modifier) {
    val label = stringResource(Res.string.piece_language)
    val plain = stringResource(Res.string.format_code_plain)
    val current = CodeLanguages.nameOf(language)
    val offered = listOf(plain to "") + CodeLanguages.BY_NAME
    val isOffered = language.isEmpty() || current != language
    val choices = if (isOffered) offered else listOf(language to language) + offered

    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        NotekeaPopUpButton(
            current.ifEmpty { plain },
            choices.map { (name, fence) ->
                NotekeaMenuItem(
                    name,
                    { onChange(fence) },
                    isChecked = name == current.ifEmpty { plain }
                )
            },
            label,
            modifier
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
        Modifier.heightIn(CODE_MIN_HEIGHT_DP.dp, CODE_MAX_HEIGHT_DP.dp)
    } else {
        Modifier
    }

    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        NotekeaTextField(
            value,
            onChange,
            modifier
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
        Modifier.fillMaxWidth(),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS)
    ) {
        onRemoveLink?.let {
            NotekeaButton(
                stringResource(Res.string.piece_remove_link),
                it,
                style = NotekeaButtonStyle.SECONDARY
            )
        }

        Spacer(Modifier.weight(1f))

        NotekeaButton(
            stringResource(Res.string.piece_cancel),
            onClose,
            style = NotekeaButtonStyle.SECONDARY
        )

        NotekeaButton(stringResource(Res.string.piece_save), onSave)
    }
}

@Preview
@Composable
private fun PieceDialogPreview() {
    NotekeaPreviewThemes {
        PieceDialog(
            PieceDraft(
                PieceContent.Code("kotlin", "val servings = 6")
            ),
            {},
            {},
            {},
            {}
        )
    }
}
