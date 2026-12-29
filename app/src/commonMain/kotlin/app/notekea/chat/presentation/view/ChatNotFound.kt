package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.sources.SourcePage
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatIntent
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.model.line
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.NotekeaOptionRow
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaStatusRing
import app.notekea.core.presentation.designsystem.components.fields.NotekeaLabeledCheckbox
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.core.web.presentation.LocalWebBrowser
import app.notekea.resources.Res
import app.notekea.resources.chat_not_found
import app.notekea.resources.chat_page_no_browser
import app.notekea.resources.chat_person_withheld
import app.notekea.resources.chat_site_clip
import app.notekea.resources.chat_site_found
import app.notekea.resources.chat_site_looking
import app.notekea.resources.chat_site_none
import app.notekea.resources.chat_site_search
import app.notekea.resources.chat_site_search_hint
import app.notekea.resources.chat_site_sources
import app.notekea.resources.chat_stopped

/**
 * "I couldn't find this in your notes" and what to do: search the vault's web source sites, then clip the ticked pages
 * found there and answer from them; nothing is clipped before the person says so.
 */
@Composable
internal fun ChatNotFound(entry: ChatEntry, onIntent: (ChatIntent) -> Unit) {
    val pages = entry.sitePages

    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        NotekeaMutedText(replyString(Res.string.chat_not_found))

        ChatWebLines(entry)

        when {
            entry.isLookingInSites -> {
                Looking(entry.progress?.found ?: 0)
            }

            // The sites are read page by page.
            pages == null && entry.sites.isNotEmpty() && !LocalWebBrowser.current.state.isReady -> {
                NotekeaMutedText(replyString(Res.string.chat_page_no_browser))
                ChatBrowserOffer({ onIntent(ChatIntent.OnSiteSearch(entry.id)) })
            }

            pages == null && entry.sites.isNotEmpty() -> {
                NotekeaOptionRow(
                    replyString(Res.string.chat_site_search, siteOf(entry.sites)),
                    { onIntent(ChatIntent.OnSiteSearch(entry.id)) },
                    supportingText = replyString(Res.string.chat_site_search_hint)
                )
            }

            pages != null && pages.isEmpty() -> {
                NotekeaMutedText(
                    replyString(Res.string.chat_site_none, siteOf(entry.sites))
                )
            }

            pages != null -> {
                Pages(entry, pages, onIntent)
            }
        }

        if (entry.canSearchWeb) {
            ChatWebOffer(
                entry.question,
                { onIntent(ChatIntent.OnWebSearch(entry.id, it)) },
                entry.webTopic ?: entry.question
            )
        }
    }
}

/** Why the web asked for gave nothing: a private person's, or a search that failed. */
@Composable
internal fun ChatWebLines(entry: ChatEntry) {
    if (entry.isPersonWithheld) NotekeaMutedText(replyString(Res.string.chat_person_withheld))
    entry.webProblem?.let { NotekeaMutedText(replyString(it.line)) }
}

/** A clip stopped before it answered: said so, with the pages it was clipping to clip again. */
@Composable
internal fun ChatStoppedClip(entry: ChatEntry, onIntent: (ChatIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        NotekeaMutedText(
            replyString(Res.string.chat_stopped),
            style = MaterialTheme.typography.bodyMedium
        )

        Pages(
            entry,
            entry.sitePages.orEmpty(),
            onIntent
        )
    }
}

@Composable
private fun Pages(entry: ChatEntry, pages: List<SourcePage>, onIntent: (ChatIntent) -> Unit) {
    Text(
        replyString(Res.string.chat_site_found),
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface
    )

    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)) {
        pages.forEach { page ->
            NotekeaLabeledCheckbox(
                page.url in entry.pickedPages,
                {
                    onIntent(
                        ChatIntent.OnSitePageToggle(entry.id, page.url)
                    )
                },
                page.about,
                Modifier.fillMaxWidth()
            )
        }
    }

    NotekeaButton(
        replyString(Res.string.chat_site_clip, entry.pickedPages.size),
        { onIntent(ChatIntent.OnSiteClip(entry.id)) },
        enabled = entry.pickedPages.isNotEmpty()
    )
}

@Composable
private fun Looking(found: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotekeaStatusRing(null)
        NotekeaMutedText(replyString(Res.string.chat_site_looking, found))
    }
}

// "wordpress.org", or "your web sources" when they come from several sites.
@Composable
private fun siteOf(sites: List<String>): String = sites.singleOrNull() ?: replyString(Res.string.chat_site_sources)

@Preview
@Composable
private fun ChatNotFoundPreview() {
    val pages = listOf(
        SourcePage(
            "https://example.com/docs/store",
            "Set up an online store",
            "Web sources/Docs.md"
        ),
        SourcePage(
            "https://example.com/docs/payments",
            "Take payments",
            "Web sources/Docs.md"
        )
    )

    NotekeaPreviewThemes {
        Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingL)) {
            ChatNotFound(
                ChatPreviewData.answered.copy(
                    outcome = TurnOutcome.NOT_FOUND,
                    sites = listOf("example.com")
                ),
                {}
            )

            ChatNotFound(
                ChatPreviewData.answered.copy(
                    outcome = TurnOutcome.NOT_FOUND,
                    sites = listOf("example.com"),
                    sitePages = pages,
                    pickedPages = setOf(pages.first().url)
                ),
                {}
            )
        }
    }
}

@Preview
@Composable
private fun ChatWebLinesPreview() {
    NotekeaPreviewThemes {
        ChatWebLines(ChatPreviewData.answered.copy(webProblem = WebSearchProblem.OFFLINE))
    }
}

@Preview
@Composable
private fun ChatStoppedClipPreview() {
    val page = SourcePage(
        "https://example.com/docs/store",
        "Set up an online store",
        "Web sources/Docs.md"
    )

    NotekeaPreviewThemes {
        ChatStoppedClip(
            ChatPreviewData.answered.copy(
                sites = listOf("example.com"),
                sitePages = listOf(page),
                pickedPages = setOf(page.url)
            ),
            {}
        )
    }
}
