package app.notekea.suggestions.presentation

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.suggestions.domain.FactCheck
import app.notekea.suggestions.domain.FactLine
import app.notekea.suggestions.domain.FactLines
import app.notekea.suggestions.domain.FolderChoice
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.TextLines
import app.notekea.suggestions.domain.VaultLook

/**
 * What the model says of the vault, kept between looks (`docs/suggestions.md`, PR D): the folder a root note belongs
 * in, and the lines that tell a linked note's facts differently. A line or note is asked again only when it changed,
 * at most [MOST_ASKS] a look and only while [isAsking] (the tab shows, a model past the small one is there).
 */
class ModelLooks(
    private val factLines: FactLines,
    private val factCheck: FactCheck,
    private val folderChoice: FolderChoice,
    private val llmEngine: LlmEngine
) {
    private val checked = mutableMapOf<String, Boolean>()
    private val chosen = mutableMapOf<String, RelativePath?>()

    suspend fun of(look: VaultLook, kinds: Set<SuggestionKind>, isAsking: Boolean): List<Suggestion> {
        // The small model told one in six lines that agree as contradicting (measured): it is not asked.
        val model = (llmEngine.readiness() as? Outcome.Success)?.value
        val canAsk = isAsking && model != null && !model.isSmall
        var asks = if (canAsk) MOST_ASKS else 0
        val found = mutableListOf<Suggestion>()

        if (SuggestionKind.CONTRADICTIONS in kinds) {
            factLines.of(look = look).forEach { fact ->
                val key = keyOf(fact = fact, look = look)

                if (key !in checked && asks > 0) {
                    asks--
                    checked[key] = check(fact = fact)
                }

                if (checked[key] == true) found += contradictionOf(fact = fact, look = look)
            }
        }

        if (SuggestionKind.FOLDERS in kinds) found += folders(look = look, asks = asks)
        return found
    }

    private suspend fun check(fact: FactLine): Boolean = factCheck.contradicts(
        line = fact.line,
        title = fact.target.nameWithoutExtension,
        excerpt = fact.excerpt
    )

    private fun contradictionOf(fact: FactLine, look: VaultLook) = Suggestion.Contradiction(
        path = fact.source,
        target = fact.target,
        words = fact.line,
        line = TextLines.lineOf(text = look.texts[fact.source]?.body.orEmpty(), index = fact.place.first),
        place = fact.place
    )

    private suspend fun folders(look: VaultLook, asks: Int): List<Suggestion.Folder> {
        var left = asks
        val filed = look.written.map { it.file.path }.filter { it.parent?.isRoot == false }
        val folders = filed.groupBy { it.parent!! }.mapValues { (_, notes) -> notes.map { it.nameWithoutExtension } }

        return look.written
            .filter { it.file.path.parent == null || it.file.path.parent?.isRoot == true }
            .mapNotNull { note ->
                val path = note.file.path
                val key = "${path.value}|${note.file.modifiedAt}|${folders.keys.size}"

                if (key !in chosen && left > 0) {
                    left--
                    val text = look.texts[path]?.body.orEmpty()
                    chosen[key] = folderChoice.of(title = path.nameWithoutExtension, text = text, folders = folders)
                }

                chosen[key]?.let { Suggestion.Folder(path = path, folder = it) }
            }
    }

    private fun keyOf(fact: FactLine, look: VaultLook): String {
        val changed = look.notes.firstOrNull { it.file.path == fact.target }?.file?.modifiedAt
        return "${fact.source.value}|${fact.target.value}|${fact.line}|$changed"
    }

    private companion object {
        const val MOST_ASKS = 6
    }
}
