package app.notekea.shell.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.attachments.AttachmentFolder
import app.notekea.core.notes.domain.attachments.AttachmentKind
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.feature.editor.domain.embeds.EmbedFinder

class GetNoteCoverUseCase(
    private val noteContentStore: NoteContentStore,
    private val vaultSettingsReader: VaultSettingsReader
) {
    private val embedFinder = EmbedFinder()

    suspend operator fun invoke(
        vaultPath: String,
        note: RelativePath,
        files: Collection<RelativePath>
    ): RelativePath? {
        val text = noteContentStore.read(vaultPath, note) ?: return null

        val embeds = embedFinder.embeds(text)
        if (embeds.isEmpty()) return null
        val setting = vaultSettingsReader.attachmentFolderPath(vaultPath)

        val resolver = LinkResolver(emptyList(), files, AttachmentFolder(setting))

        return embeds.firstNotNullOfOrNull { embed ->
            embed.fileAmong(resolver, note)?.takeIf {
                AttachmentKind.of(name = it.name) == AttachmentKind.IMAGE
            }
        }
    }
}
