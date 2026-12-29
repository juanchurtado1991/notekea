package app.notekea.chat.presentation.view

import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatPreviewData
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.chat.domain.sources.FoundSource
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaCard
import app.notekea.core.presentation.designsystem.components.NotekeaChip
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.fields.NotekeaLabeledCheckbox
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopUpButton
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.web.domain.WebResult
import app.notekea.resources.Res
import app.notekea.resources.chat_sources_found
import app.notekea.resources.chat_sources_hint
import app.notekea.resources.chat_sources_left
import app.notekea.resources.chat_sources_left_hint
import app.notekea.resources.chat_sources_never
import app.notekea.resources.chat_sources_new
import app.notekea.resources.chat_sources_omitted
import app.notekea.resources.chat_sources_read
import app.notekea.resources.chat_sources_remember
import app.notekea.resources.chat_sources_trust
import app.notekea.resources.chat_sources_trusted

private const val INITIAL_DP = 18

/**
 * The sources a web search found, to approve before any is read: a checkbox row each, trusted ones ticked, new ones
 * with Remember ▾ (always or never trust the site), and the omitted ones counted. Under an end that read none of those
 * ticked, the ones left, none ticked.
 */
@Composable
internal fun ChatFoundSources(
    entry: ChatEntry,
    onIntent: (ChatIntent) -> Unit
) {
    val sources = entry.foundSources
    val picked = entry.pickedSources
    val omitted = entry.omittedSources
    val isLeft = entry.action != null

    NotekeaCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(NotekeaDimensions.SpacingM),
            Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            Text(
                if (isLeft) {
                    replyString(Res.string.chat_sources_left)
                } else {
                    replyString(Res.string.chat_sources_found, sources.size)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            NotekeaMutedText(
                replyString(if (isLeft) Res.string.chat_sources_left_hint else Res.string.chat_sources_hint)
            )

            sources.forEach { source ->
                SourceRow(
                    source,
                    source.result.url in picked,
                    { onIntent(ChatIntent.OnSourceToggle(entry.id, source.result.url)) },
                    { onIntent(ChatIntent.OnSourceTrust(source.result.domain, it)) }
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                Arrangement.spacedBy(NotekeaDimensions.SpacingS),
                Alignment.CenterVertically
            ) {
                val omittedLine = replyString(Res.string.chat_sources_omitted, omitted)
                val left = if (omitted > 0) omittedLine else ""

                NotekeaMutedText(
                    left,
                    Modifier.weight(1f)
                )

                NotekeaButton(
                    replyString(Res.string.chat_sources_read, picked.size),
                    { onIntent(ChatIntent.OnSourcesRead(entry.id)) },
                    enabled = picked.isNotEmpty(),
                    style = NotekeaButtonStyle.PRIMARY
                )
            }
        }
    }
}

@Composable
private fun SourceRow(
    source: FoundSource,
    isPicked: Boolean,
    onToggle: () -> Unit,
    onTrust: (Boolean) -> Unit
) {
    val isTrusted = source.trust == SourceTrust.Trust.TRUSTED

    Row(
        Modifier.fillMaxWidth(),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        val site = if (isTrusted) {
            source.result.domain
        } else {
            replyString(Res.string.chat_sources_new, source.result.domain)
        }

        NotekeaLabeledCheckbox(
            isPicked,
            onToggle,
            source.result.title,
            Modifier.weight(1f),
            site
        ) { Initial(source.result.domain) }

        if (isTrusted) {
            NotekeaChip(replyString(Res.string.chat_sources_trusted))
        } else {
            val remember = replyString(Res.string.chat_sources_remember)

            NotekeaPopUpButton(
                remember,
                listOf(
                    NotekeaMenuItem(
                        replyString(Res.string.chat_sources_trust, source.result.domain),
                        { onTrust(true) }
                    ),
                    NotekeaMenuItem(
                        replyString(Res.string.chat_sources_never, source.result.domain),
                        { onTrust(false) }
                    )
                ),
                remember
            )
        }
    }
}

// The site's first letter on a quiet square, in place of a favicon, which would be a request of its own.
@Composable
private fun Initial(domain: String) {
    Box(
        Modifier
            .size(size = INITIAL_DP.dp)
            .background(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.shapes.extraSmall
            ),
        Alignment.Center
    ) {
        Text(
            domain.take(1).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview
@Composable
private fun ChatFoundSourcesPreview() {
    NotekeaPreviewThemes {
        ChatFoundSources(
            ChatPreviewData.answered.copy(
                foundSources = listOf(
                    FoundSource(
                        WebResult("Tomato under glass", "https://www.fao.org/tomato", ""),
                        SourceTrust.Trust.TRUSTED
                    ),
                    FoundSource(
                        WebResult("Drip irrigation", "https://www.ucr.ac.cr/drip", ""),
                        SourceTrust.Trust.NEW
                    )
                ),
                pickedSources = setOf("https://www.fao.org/tomato"),
                omittedSources = 2
            ),
            {}
        )
    }
}
