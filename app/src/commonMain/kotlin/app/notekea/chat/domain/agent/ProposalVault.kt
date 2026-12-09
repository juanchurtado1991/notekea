package app.notekea.chat.domain.agent

import app.notekea.chat.domain.plan.ReadPage
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The vault a proposal is checked against: its [path], its [notes], the note open in the window, the [pages] the
 * turn read, which a note it writes may be written from, and the charts the chat's last answer [drawn].
 */
class ProposalVault(
    val path: String,
    val notes: Collection<NoteEntry>,
    val openNote: RelativePath?,
    val pages: List<ReadPage> = emptyList(),
    val drawn: Set<RelativePath> = emptySet()
)
