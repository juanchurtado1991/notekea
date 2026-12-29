package app.notekea.chat.domain.skill

import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/**
 * What a vault tells the chat about itself: an instructions note always read, and the person's own skills, a note each
 * in a folder.
 */
class VaultGuide(private val noteTextCache: NoteTextCache) {
    /** The text of the vault's instructions note; null when the vault has none or it is empty. */
    suspend fun instructionsOf(vaultPath: String, notes: Collection<NoteEntry>): String? {
        val entry = entryAt(INSTRUCTIONS, notes) ?: return null

        return noteTextCache
            .bodyOf(vaultPath, entry)
            ?.trim()
            ?.take(n = INSTRUCTIONS_CHARS)
            ?.takeIf { it.isNotBlank() }
    }

    /** The lines of the chat's memory; empty when the vault has none. */
    suspend fun memoryOf(vaultPath: String, notes: Collection<NoteEntry>): List<MemoryLine> {
        val entry = entryAt(MEMORY, notes) ?: return emptyList()
        return MemoryNote.linesOf(noteTextCache.bodyOf(vaultPath, entry).orEmpty())
    }

    private fun entryAt(path: RelativePath, notes: Collection<NoteEntry>): NoteEntry? {
        val key = nameKeyOf(path.value)
        return notes.firstOrNull { nameKeyOf(it.file.path.value) == key }
    }

    /**
     * The app's skills plus the notes of [SKILLS_FOLDER], each a skill named as its note and described by its first
     * line; a same-named one replaces the app's.
     */
    suspend fun skillsOf(vaultPath: String, notes: Collection<NoteEntry>): List<Skill> {
        val written = textsOf(vaultPath = vaultPath, notes = ownOf(notes).take(MAX_SKILLS)).mapNotNull { (path, text) ->
            skillOf(path.nameWithoutExtension, text)?.let { kept(it) }
        }

        val names = written.mapTo(HashSet()) { it.name.lowercase() }

        return BuiltInSkills.all.filter {
            it.name.lowercase() !in names
        } + written.sortedBy { it.name }
    }

    /** The names of the person's instructions and skills a turn is not given whole: too long, or past [MAX_SKILLS]. */
    suspend fun cutIn(vaultPath: String, notes: Collection<NoteEntry>): List<String> {
        val instructions = entryAt(INSTRUCTIONS, notes)
        val own = ownOf(notes)
        val texts = textsOf(vaultPath, own.take(MAX_SKILLS) + listOfNotNull(instructions))

        val long = texts.filter { (path, text) ->
            if (path == instructions?.file?.path) {
                text.length > INSTRUCTIONS_CHARS
            } else {
                wordsOf(text).length > SKILL_CHARS
            }
        }

        return (long.keys + own.drop(MAX_SKILLS).map { it.file.path }).map { it.bare() }
    }

    // In one order, so that the skills past [MAX_SKILLS] are the same in every turn.
    private fun ownOf(notes: Collection<NoteEntry>): List<NoteEntry> = notes
        .filter { it.file.path.isMarkdown && it.file.path.isWithinNamed(SKILLS_FOLDER) }
        .sortedBy { nameKeyOf(it.file.path.value) }

    // One that replaces an app's skill changes only its words: its work, its tools and its limits stay the app's.
    private fun kept(skill: Skill): Skill {
        val app = BuiltInSkills.all.firstOrNull { it.name == skill.name } ?: return skill
        return app.copy(description = skill.description, instructions = skill.instructions)
    }

    private fun skillOf(name: String, text: String): Skill? {
        val lines = linesOf(text)

        val description = lines.firstOrNull()?.let { first ->
            LineMarks.of(line = first).run {
                if (isHeading) headingTitle else first
            }
        } ?: return null

        return Skill(
            nameKeyOf(name),
            description.take(DESCRIPTION_CHARS),
            wordsOf(text)
                .ifEmpty { description }
                .take(SKILL_CHARS)
        )
    }

    // What a skill's note says under its first line.
    private fun wordsOf(text: String): String = linesOf(text).drop(1).joinToString("\n")

    private fun linesOf(text: String): List<String> = text
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    /** The text of each of [notes] that can be read, without its frontmatter's edges of blank space. */
    suspend fun textsOf(
        vaultPath: String,
        notes: List<NoteEntry>
    ): Map<RelativePath, String> = noteTextCache
        .textsOf(vaultPath = vaultPath, notes = notes)
        .mapValues { it.value.body.trim() }

    companion object {
        /** Place of the vault's instructions note, in Notekea's own folder. */
        val INSTRUCTIONS = RelativePath("notekea/Notekea.md")
        val MEMORY = MemoryNote.PATH

        private val SKILLS_FOLDER = RelativePath("notekea/skills")

        // Always in the prompt, so short: about 500 tokens of instructions, 300 of a skill.
        private const val INSTRUCTIONS_CHARS = 2_000
        private const val SKILL_CHARS = 1_200
        private const val DESCRIPTION_CHARS = 120
        private const val MAX_SKILLS = 12
    }
}
