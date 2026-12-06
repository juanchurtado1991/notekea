package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.mentions.LinkMentionUseCase
import app.notekea.core.notes.domain.mentions.NoteMention

/**
 * Links each name a note wrote, where it first wrote it, from the last in the note to the first so the places found
 * still hold; a name changed since it was found is left. Returns the note's text before and after, for an editor
 * that has it open, or null when none was linked.
 */
class LinkMentionsUseCase(
    private val linkMention: LinkMentionUseCase,
    private val noteContentStore: NoteContentStore
) {
    suspend operator fun invoke(
        vaultPath: String,
        mentions: Suggestion.Mentions,
        notes: Collection<NoteEntry>
    ): NoteRewrite? {
        val entries = notes.associateBy { it.file.path }
        val paths: Collection<RelativePath> = entries.keys

        val original = noteContentStore.read(
            vaultPath = vaultPath,
            path = mentions.path
        ) ?: return null

        val linked = mentions
            .named
            .entries
            .sortedByDescending { it.value.first }
            .count { (target, range) ->
                val note = entries[target] ?: return@count false

                val mention = NoteMention(
                    source = mentions.path,
                    range = range,
                    count = 1,
                    passage = "",
                    highlight = range
                )

                linkMention(vaultPath = vaultPath, mention = mention, note = note, notes = paths)
            }

        if (linked == 0) return null

        val updated = noteContentStore.read(
            vaultPath = vaultPath,
            path = mentions.path
        ) ?: return null

        return NoteRewrite(
            path = mentions.path,
            original = original,
            updated = updated,
            linkCount = linked
        )
    }
}
