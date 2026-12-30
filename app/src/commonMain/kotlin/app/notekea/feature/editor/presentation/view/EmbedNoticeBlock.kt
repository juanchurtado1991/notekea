package app.notekea.feature.editor.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.designsystem.components.attachments.NotekeaEmbedNotice
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.feature.editor.domain.embeds.EmbedProblem
import app.notekea.feature.editor.presentation.attachments.AttachmentView
import app.notekea.feature.editor.presentation.attachments.SECTION_SEPARATOR
import app.notekea.feature.editor.presentation.attachments.noteLinkOf
import app.notekea.feature.editor.presentation.model.EditorIntent
import app.notekea.feature.editor.presentation.reading.ReadLink
import app.notekea.resources.Res
import app.notekea.resources.embed_circular
import app.notekea.resources.embed_create_note
import app.notekea.resources.embed_missing_block
import app.notekea.resources.embed_missing_heading
import app.notekea.resources.embed_missing_note
import app.notekea.resources.embed_read_failed
import app.notekea.resources.embed_too_deep
import app.notekea.resources.embed_unreadable_note
import app.notekea.resources.embedded_note_open
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun EmbedNoticeBlock(
    view: AttachmentView.Notice,
    onIntent: (EditorIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val problem = view.problem
    val target = view.embed.target
    val name = MarkdownPatterns.noteOfTarget(target).trim()

    val anchor = MarkdownPatterns.anchorOfTarget(target).trim()

    val shownName = view.path?.nameWithoutExtension ?: name

    val open = { link: ReadLink.Note -> onIntent(EditorIntent.OnLinkClick(link)) }

    val openNote = view.path?.let { path ->
        { open(noteLinkOf(path)) }
    }

    val onAction = when (problem) {
        EmbedProblem.MISSING_NOTE -> {
            {
                open(ReadLink.Note(name, LinkKind.WIKI))
            }
        }

        else -> {
            openNote ?: {}
        }
    }

    val actionLabel = when (problem) {
        EmbedProblem.MISSING_NOTE -> stringResource(Res.string.embed_create_note)

        EmbedProblem.MISSING_SECTION,
        EmbedProblem.UNREADABLE_NOTE,
        EmbedProblem.READ_FAILED,
        EmbedProblem.TOO_DEEP -> stringResource(Res.string.embedded_note_open)

        EmbedProblem.CIRCULAR -> null
    }

    NotekeaEmbedNotice(
        listOf(shownName, anchor)
            .filter {
                it.isNotBlank()
            }.joinToString(SECTION_SEPARATOR),
        messageOf(problem, shownName, anchor),
        modifier,
        problem == EmbedProblem.CIRCULAR || problem == EmbedProblem.TOO_DEEP,
        actionLabel,
        onAction
    )
}

@Composable
private fun messageOf(
    problem: EmbedProblem,
    name: String,
    anchor: String
): String = when (problem) {
    EmbedProblem.MISSING_NOTE -> {
        stringResource(Res.string.embed_missing_note)
    }

    EmbedProblem.UNREADABLE_NOTE -> {
        stringResource(Res.string.embed_unreadable_note)
    }

    EmbedProblem.READ_FAILED -> {
        stringResource(Res.string.embed_read_failed)
    }

    EmbedProblem.MISSING_SECTION -> {
        val isBlock = anchor.startsWith(MarkdownSyntax.BLOCK_ANCHOR_CHAR)

        stringResource(
            if (isBlock) Res.string.embed_missing_block else Res.string.embed_missing_heading,
            name,
            anchor
        )
    }

    EmbedProblem.CIRCULAR -> {
        stringResource(Res.string.embed_circular)
    }

    EmbedProblem.TOO_DEEP -> {
        stringResource(Res.string.embed_too_deep, EmbedProblem.MAX_EMBED_DEPTH)
    }
}
