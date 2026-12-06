package app.notekea.suggestions.presentation

import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.suggestions.domain.FactCheck
import app.notekea.suggestions.domain.FactLine
import app.notekea.suggestions.domain.FactLines
import app.notekea.suggestions.domain.FolderChoice
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.TextLines
import app.notekea.suggestions.domain.VaultLook

/**
 * What the model says of the vault (`docs/suggestions.md`, PR D): the folder a root note belongs in, and the lines that
 * tell a linked note's facts differently. The code finds what to ask ([of], kept answers only); the model is asked
 * only when the person asks ([ask]), one question at a time, and a line or note again only when it changed.
 */
class ModelLooks(
    private val factLines: FactLines,
    private val factCheck: FactCheck,
    private val folderChoice: FolderChoice,
    private val llmEngine: LlmEngine
) {
    private val dailyNotes = DailyNotes()
    private val checked = mutableMapOf<String, Boolean>()
    private val chosen = mutableMapOf<String, RelativePath?>()

    /** What the model already said of [look]'s notes, as they are now; what it was asked of before is let go. */
    fun of(look: VaultLook, kinds: Set<SuggestionKind>): List<Suggestion> {
        val questions = questionsOf(look = look, kinds = kinds)
        checked.keys.retainAll(questions.facts.map { it.first }.toSet())
        chosen.keys.retainAll(questions.roots.map { it.first }.toSet())

        val facts = questions
            .facts
            .filter {
                checked[it.first] == true
            }
            .map { contradictionOf(it.second, look) }

        val folders = questions.roots.mapNotNull { (key, path) ->
            chosen[key]?.takeIf {
                it in questions.folders
            }?.let { Suggestion.Folder(path = path, folder = it) }
        }

        return facts + folders
    }

    /**
     * Asks the model what it was not asked of [look], one question at a time, [onAnswer] after each; what it cannot
     * answer is not kept, so it is asked again next time.
     */
    suspend fun ask(
        look: VaultLook,
        kinds: Set<SuggestionKind>,
        onAnswer: suspend () -> Unit
    ): ModelLook {
        val model = (llmEngine.readiness() as? Outcome.Success)?.value
        if (model == null || model.isSmall) return ModelLook.NO_MODEL
        val questions = questionsOf(look = look, kinds = kinds)

        return try {
            questions
                .facts
                .filter {
                    it.first !in checked
                }
                .forEach { (key, fact) ->
                    checked[key] = check(fact = fact)
                    onAnswer()
                }

            questions
                .roots
                .filter {
                    it.first !in chosen
                }
                .forEach { (key, path) ->
                    val text = look.texts[path]?.body.orEmpty()

                    chosen[key] = folderChoice.of(
                        title = path.nameWithoutExtension,
                        text = text,
                        folders = questions.folders
                    )

                    onAnswer()
                }

            ModelLook.READY
        } catch (failure: LlmException) {
            ModelLook.FAILED
        }
    }

    /** Whether the model has something to be asked of [look]. */
    fun hasQuestions(look: VaultLook, kinds: Set<SuggestionKind>): Boolean {
        val questions = questionsOf(look = look, kinds = kinds)

        val isFactAsked = questions.facts.all {
            it.first in checked
        }

        return !isFactAsked || questions.roots.any { it.first !in chosen }
    }

    private suspend fun check(fact: FactLine): Boolean = factCheck.contradicts(
        line = fact.line,
        title = fact.target.nameWithoutExtension,
        excerpt = fact.excerpt
    )

    private fun questionsOf(look: VaultLook, kinds: Set<SuggestionKind>): Questions {
        val facts = if (SuggestionKind.CONTRADICTIONS in kinds) {
            factLines.of(look = look)
        } else {
            emptyList()
        }

        val folders = foldersOf(look = look)

        val shown = folders
            .keys
            .map { it.value }
            .sorted()
            .joinToString(separator = ",")

        val roots = if (SuggestionKind.FOLDERS in kinds) rootNotesOf(look = look) else emptyList()

        return Questions(
            facts = facts.map {
                keyOf(fact = it) to it
            },
            roots = roots.map {
                "${it.first.value}|${it.second}|$shown" to it.first
            },
            folders = folders
        )
    }

    // The vault's folders, each by its notes' names, as the model is shown them.
    private fun foldersOf(look: VaultLook): Map<RelativePath, List<String>> = look
        .written
        .mapNotNull { note ->
            note
                .file
                .path
                .parent
                ?.takeUnless { it.isRoot }
                ?.let {
                    it to note.file.path
                }
        }
        .groupBy(
            keySelector = { it.first },
            valueTransform = { it.second.nameWithoutExtension }
        )

    // The notes at the root but the daily notes, kept there by their date's name, with when they changed.
    private fun rootNotesOf(look: VaultLook) = look
        .written
        .filter {
            it.file.path.parent == null || it.file.path.parent?.isRoot == true
        }
        .filter {
            dailyNotes.dateOf(path = it.file.path, settings = look.daily) == null
        }
        .map {
            it.file.path to it.file.modifiedAt
        }

    private fun contradictionOf(fact: FactLine, look: VaultLook) = Suggestion.Contradiction(
        path = fact.source,
        target = fact.target,
        words = fact.line,
        line = TextLines.lineOf(
            text = look.texts[fact.source]?.body.orEmpty(),
            index = fact.place.first
        ),
        place = fact.place
    )

    // A line is asked again when it or the other note's lines on it change.
    private fun keyOf(fact: FactLine): String =
        "${fact.source.value}|${fact.target.value}|${fact.line}|${fact.excerpt}"

    private class Questions(
        val facts: List<Pair<String, FactLine>>,
        val roots: List<Pair<String, RelativePath>>,
        val folders: Map<RelativePath, List<String>>
    )
}
