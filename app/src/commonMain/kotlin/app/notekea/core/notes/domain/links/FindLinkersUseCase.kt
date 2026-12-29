package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.AttachmentFolder
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader

/** For each of [targets], the notes whose links or embeds resolve to it, sorted by path. */
class FindLinkersUseCase(
    private val noteTextCache: NoteTextCache,
    private val linkFinder: LinkFinder,
    private val vaultSettingsReader: VaultSettingsReader
) {
    suspend operator fun invoke(
        vaultPath: String,
        notes: Collection<NoteEntry>,
        attachments: Collection<RelativePath>,
        targets: Set<RelativePath>
    ): Map<RelativePath, List<RelativePath>> {
        val resolver = LinkResolver(
            notes.map { it.file.path },
            attachments,
            AttachmentFolder(vaultSettingsReader.attachmentFolderPath(vaultPath))
        )

        val pairs = noteTextCache
            .textsOf(vaultPath = vaultPath, notes = notes)
            .flatMap { (source, text) ->
                linkFinder
                    .findWithAttachments(markdown = text.body)
                    .mapNotNull { resolver.closest(it, source) }
                    .filter {
                        it in targets
                    }.distinct()
                    .map {
                        it to source
                    }
            }

        val grouped = pairs.groupBy(
            { it.first },
            { it.second }
        )

        return grouped.mapValues { (_, sources) ->
            sources.sortedBy { it.value }
        }
    }
}
