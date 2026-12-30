package app.notekea.core.notes.domain

import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader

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
