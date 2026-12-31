package app.notekea.feature.chat.presentation.view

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
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaButtonStyle
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.NotekeaOptionRow
import app.notekea.core.designsystem.components.feedback.NotekeaStatusRing
import app.notekea.core.designsystem.components.fields.NotekeaLabeledCheckbox
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.web.presentation.LocalWebBrowser
import app.notekea.feature.chat.domain.sources.SourcePage
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatIntent
import app.notekea.feature.chat.presentation.model.line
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
import app.notekea.resources.chat_stop
import app.notekea.resources.chat_stopped
import app.notekea.resources.error_unexpected

@Composable
internal fun ChatNotFound(entry: ChatEntry, onIntent: (ChatIntent) -> Unit) {
    val pages = entry.sitePages
    val isSiteOffered = pages == null && entry.sites.isNotEmpty()
    val isBrowserOffered = isSiteOffered && !LocalWebBrowser.current.state.isReady

    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        NotekeaMutedText(replyString(Res.string.chat_not_found))
        ReadInPart(entry)
        ChatWebLines(entry)

        entry.siteProblem?.takeUnless { isBrowserOffered }?.let { NotekeaMutedText(pageProblemText(it)) }
        if (entry.isSiteSearchBroken) NotekeaMutedText(replyString(Res.string.error_unexpected))

        when {
            entry.isLookingInSites -> {
                Looking(entry.progress?.found ?: 0, { onIntent(ChatIntent.OnSiteSearchStop(entry.id)) })
            }

            isBrowserOffered -> {
                NotekeaMutedText(replyString(Res.string.chat_page_no_browser))
                ChatBrowserOffer({ onIntent(ChatIntent.OnSiteSearch(entry.id)) })
            }

            isSiteOffered -> {
                NotekeaOptionRow(
                    replyString(Res.string.chat_site_search, siteOf(entry.sites)),
                    { onIntent(ChatIntent.OnSiteSearch(entry.id)) },
                    supportingText = replyString(Res.string.chat_site_search_hint)
                )
            }

            pages != null && pages.isEmpty() -> {
                NotekeaMutedText(replyString(Res.string.chat_site_none, siteOf(entry.sites)))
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

@Composable
internal fun ChatWebLines(entry: ChatEntry) {
    if (entry.isPersonWithheld) NotekeaMutedText(replyString(Res.string.chat_person_withheld))
    entry.webProblem?.let { NotekeaMutedText(replyString(it.line)) }
}

@Composable
internal fun ChatStoppedClip(entry: ChatEntry, onIntent: (ChatIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS)) {
        NotekeaMutedText(replyString(Res.string.chat_stopped), style = MaterialTheme.typography.bodyMedium)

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
                    onIntent(ChatIntent.OnSitePageToggle(entry.id, page.url))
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
private fun Looking(found: Int, onStop: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NotekeaStatusRing(null)
        NotekeaMutedText(replyString(Res.string.chat_site_looking, found), Modifier.weight(1f))

        NotekeaButton(replyString(Res.string.chat_stop), onStop, style = NotekeaButtonStyle.TEXT)
    }
}

@Composable
private fun siteOf(sites: List<String>): String = sites.singleOrNull() ?: replyString(Res.string.chat_site_sources)
