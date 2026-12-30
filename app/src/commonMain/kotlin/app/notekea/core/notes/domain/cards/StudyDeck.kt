package app.notekea.core.notes.domain.cards

import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.core.notes.domain.text.TextTagFinder

object StudyDeck {
    const val TAG = "flashcards"

    fun isDeck(note: NoteEntry): Boolean = note.hasTag(TAG)

    fun isTagged(text: String): Boolean {
        val document = NoteDocument.fromText(text)

        val tags = FrontmatterReader().metadataOf(header = document.header).tags +
            TextTagFinder().tags(document.body.lineSequence())

        return tags.any { MarkdownSyntax.isTagUnder(it, TAG) }
    }
}
