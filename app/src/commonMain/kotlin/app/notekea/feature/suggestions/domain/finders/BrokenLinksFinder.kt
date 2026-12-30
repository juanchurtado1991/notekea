package app.notekea.feature.suggestions.domain.finders

import app.notekea.core.common.lineNumberAt
import app.notekea.core.notes.domain.links.BrokenLinks
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.feature.suggestions.domain.Suggestion
import app.notekea.feature.suggestions.domain.VaultLook

internal class BrokenLinksFinder(linkFinder: LinkFinder) {
    private val brokenLinks = BrokenLinks(linkFinder)

    fun of(look: VaultLook): List<Suggestion.BrokenLink> = brokenLinks
        .of(look.notes, look.attachments, look.texts, look.today, look.daily, look.templatesFolder)
        .map { link ->
            val line = look.texts[link.source]
                ?.body
                .orEmpty()
                .lineNumberAt(link.place.first)
            Suggestion.BrokenLink(link.source, line, link.target, link.place)
        }
}
