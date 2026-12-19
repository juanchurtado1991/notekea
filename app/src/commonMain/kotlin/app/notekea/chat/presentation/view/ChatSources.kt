package app.notekea.chat.presentation.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.core.presentation.designsystem.components.NotekeaCitationChip
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.chat_from_notes
import app.notekea.resources.chat_from_web

private const val HEADING_SEPARATOR = " › "

/**
 * What an answer is from, one per line as a document's references (macOS redesign 7B), the notes apart from the web
 * (the developer, 2026-12-07): each note by its citation's number and the heading the passage is under, opening the
 * passage; each page by its title and site, opening it in the browser.
 */
@Composable
internal fun ChatSources(
    sources: List<AnswerSource>,
    pages: List<ReadPage>,
    onSourceClick: (AnswerSource) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
    ) {
        if (sources.isNotEmpty()) {
            GroupLabel(text = replyString(resource = Res.string.chat_from_notes))

            sources.forEach { source ->
                SourceLine(
                    source = source,
                    onClick = { onSourceClick(source) }
                )
            }
        }

        if (pages.isNotEmpty()) {
            val uriHandler = LocalUriHandler.current

            GroupLabel(text = replyString(resource = Res.string.chat_from_web))

            pages.forEach { page ->
                PageLine(
                    page = page,
                    onClick = { uriHandler.openUri(uri = page.address) }
                )
            }
        }
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun PageLine(page: ReadPage, onClick: () -> Unit) {
    val site = page
        .address
        .substringAfter(delimiter = "://")
        .substringBefore(delimiter = '/')

    val title = page.title.ifBlank { site }

    Text(
        text = "$title · $site",
        modifier = Modifier
            .clip(shape = MaterialTheme.shapes.small)
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                horizontal = NotekeaDimensions.SpacingXs / 2,
                vertical = NotekeaDimensions.SpacingXs / 2
            ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun SourceLine(source: AnswerSource, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.small

    val place = (listOf(source.note.nameWithoutExtension) + source.headingPath.drop(n = 1))
        .joinToString(separator = HEADING_SEPARATOR)

    Row(
        modifier = Modifier
            .clip(shape = shape)
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                start = NotekeaDimensions.SpacingXs / 2,
                end = NotekeaDimensions.SpacingS,
                top = NotekeaDimensions.SpacingXs / 2,
                bottom = NotekeaDimensions.SpacingXs / 2
            ),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // The row opens the passage: the chip is no second button for it.
        NotekeaCitationChip(number = source.number, snippet = source.text, onClick = null)

        Text(
            text = place,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview
@Composable
private fun ChatSourcesPreview() {
    NotekeaPreviewThemes {
        ChatSources(
            sources = ChatPreviewData.sources,
            pages = listOf(ReadPage(address = "https://ghost.dev/docs", text = "Ghost Serializer")),
            onSourceClick = {}
        )
    }
}
