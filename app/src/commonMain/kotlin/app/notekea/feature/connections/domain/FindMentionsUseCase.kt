package app.notekea.feature.connections.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.notes.domain.files.NaturalNameComparator
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.linkSpan
import app.notekea.core.notes.domain.links.mayName
import app.notekea.core.notes.domain.mentions.MentionFinder
import app.notekea.core.notes.domain.mentions.NoteMention
import app.notekea.core.notes.domain.text.NoteText

class FindMentionsUseCase(private val linkFinder: LinkFinder, private val mentionFinder: MentionFinder) {
    operator fun invoke(
        note: NoteEntry,
        notes: Collection<RelativePath>,
        texts: Map<RelativePath, NoteText>
    ): NoteMentions {
        val path = note.file.path

        val names = (listOf(path.nameWithoutExtension) + note.metadata.aliases)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { nameKeyOf(it) }

        val resolver = LinkResolver(notes)
        val linked = mutableListOf<NoteMention>()
        val unlinked = mutableListOf<NoteMention>()

        texts.forEach { (source, text) ->
            val isSkipped = source == path || !mayName(text.body, names)

            if (isSkipped) return@forEach

            val links = linksTo(
                text.body,
                source,
                path,
                resolver
            )

            val places = links.ifEmpty { mentionFinder.find(text.body, names) }

            if (places.isEmpty()) return@forEach

            val mention = mentionOf(source, text.body, places)

            if (links.isEmpty()) unlinked += mention else linked += mention
        }

        return NoteMentions(linked.sortedWith(order), unlinked.sortedWith(order))
    }

    private fun linksTo(
        body: String,
        source: RelativePath,
        target: RelativePath,
        resolver: LinkResolver
    ): List<IntRange> = linkFinder
        .find(markdown = body)
        .filter {
            resolver.closest(link = it, source = source) == target
        }.map { linkSpan(body, it) }

    private fun mentionOf(source: RelativePath, body: String, places: List<IntRange>): NoteMention {
        val first = places.first()

        val (passage, highlight) = MentionPassage.of(body, first)

        return NoteMention(
            source,
            first,
            places.size,
            passage,
            highlight
        )
    }

    private companion object {
        val names = NaturalNameComparator()
        val order = compareBy<NoteMention, String>(names) { it.source.nameWithoutExtension }
            .thenBy { it.source.value }
    }
}
