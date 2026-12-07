package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath

/**
 * For each of [targets], the notes whose links or embeds lead to it, as following them would: those a deletion leaves
 * showing it as missing, sorted by path. A target no note leads to has none.
 */
class FindLinkersUseCase(
    private val noteTextCache: NoteTextCache,
    private val linkFinder: LinkFinder
) {
    suspend operator fun invoke(
        vaultPath: String,
        notes: Collection<NoteEntry>,
        attachments: Collection<RelativePath>,
        targets: Set<RelativePath>
    ): Map<RelativePath, List<RelativePath>> {
        val resolver = LinkResolver(
            notePaths = notes.map { it.file.path },
            attachmentPaths = attachments
        )

        val pairs = noteTextCache
            .textsOf(vaultPath = vaultPath, notes = notes)
            .flatMap { (source, text) ->
                linkFinder
                    .findWithAttachments(markdown = text.body)
                    .mapNotNull { resolver.closest(link = it, source = source) }
                    .filter {
                        it in targets && it != source
                    }
                    .distinct()
                    .map {
                        it to source
                    }
            }

        val grouped = pairs.groupBy(
            keySelector = { it.first },
            valueTransform = { it.second }
        )

        return grouped.mapValues { (_, sources) ->
            sources.sortedBy { it.value }
        }
    }
}
