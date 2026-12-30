package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.writing.ReadPage
import app.notekea.feature.chat.domain.writing.WebLinks

class ProposalVault(
    val path: String,
    val notes: Collection<NoteEntry>,
    val openNote: RelativePath?,
    val pages: List<ReadPage> = emptyList(),
    val drawn: Set<RelativePath> = emptySet(),
    val charts: Collection<RelativePath> = emptySet(),
    val links: WebLinks = WebLinks(pages)
)
