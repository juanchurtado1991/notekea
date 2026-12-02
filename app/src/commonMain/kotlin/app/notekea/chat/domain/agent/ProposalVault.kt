package app.notekea.chat.domain.agent

import app.notekea.chat.domain.plan.ReadPage
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath

/**
 * The vault a proposal is checked against: its [path], its [notes], the note open in the window, and the [pages] the
 * turn read, which a note it writes may be written from.
 */
class ProposalVault(
    val path: String,
    val notes: Collection<NoteEntry>,
    val openNote: RelativePath?,
    val pages: List<ReadPage> = emptyList()
)
