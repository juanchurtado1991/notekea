package app.notekea.chat.domain.finish

import app.notekea.chat.domain.writing.ReadPage
import app.notekea.chat.domain.writing.WebLinks
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

class ProposalVault(
    val path: String,
    val notes: Collection<NoteEntry>,
    val openNote: RelativePath?,
    val pages: List<ReadPage> = emptyList(),
    val drawn: Set<RelativePath> = emptySet(),
    val charts: Collection<RelativePath> = emptySet(),
    val links: WebLinks = WebLinks(pages)
)
