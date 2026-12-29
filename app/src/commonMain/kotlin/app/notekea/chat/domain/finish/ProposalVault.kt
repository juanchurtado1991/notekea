package app.notekea.chat.domain.finish

import app.notekea.chat.domain.writing.ReadPage
import app.notekea.chat.domain.writing.WebLinks
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The vault a proposal is checked against: its [path], its [notes], the note open in the window, the [pages] the
 * turn read, which a note it writes may be written from, the charts the chat's last answer [drawn], and the vault's
 * [charts], which a link may lead to; and what the web [links] it writes may lead to.
 */
class ProposalVault(
    val path: String,
    val notes: Collection<NoteEntry>,
    val openNote: RelativePath?,
    val pages: List<ReadPage> = emptyList(),
    val drawn: Set<RelativePath> = emptySet(),
    val charts: Collection<RelativePath> = emptySet(),
    val links: WebLinks = WebLinks(pages)
)
