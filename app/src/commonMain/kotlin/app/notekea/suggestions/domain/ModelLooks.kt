package app.notekea.suggestions.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.lineNumberAt
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.suggestions.domain.SuggestionKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet

/**
 * What the model says of the vault: the folder a root note belongs in and lines that tell a linked note's facts
 * differently; asked only when the person asks ([ask]).
 */
class ModelLooks(
    private val factLines: FactLines,
    private val factCheck: FactCheck,
    private val folderChoice: FolderChoice,
    private val llmEngine: LlmEngine
) {
    // Read and pruned while the model is asked, on other threads.
    private val answers = MutableStateFlow(Answers())

    /**
     * What the model already said of [look]'s notes, as they are now, and whether it has more to be asked; what it was
     * asked of before is let go.
     */
    fun of(look: VaultLook, kinds: Set<SuggestionKind>): Said {
        val questions = questionsOf(look, kinds)
        val (checked, chosen) = answers.updateAndGet { it.onlyOf(questions) }

        val facts = questions
            .facts
            .filter {
                checked[it.first] == true
            }.map { contradictionOf(it.second, look) }

        val folders = questions.roots.mapNotNull { (key, path) ->
            chosen[key]
                ?.takeIf {
                    it in questions.folders
                }?.let { Suggestion.Folder(path, it) }
        }

        val isFactAsked = questions.facts.all { it.first in checked }
        val hasQuestions = !isFactAsked || questions.roots.any { it.first !in chosen }

        return Said(facts + folders, hasQuestions)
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
        if (model == null) return ModelLook.NO_MODEL
        val questions = questionsOf(look, kinds)

        return try {
            questions
                .facts
                .filter {
                    it.first !in answers.value.checked
                }.forEach { (key, fact) ->
                    val isTold = check(fact)
                    answers.update { it.copy(it.checked + (key to isTold)) }
                    onAnswer()
                }

            questions
                .roots
                .filter {
                    it.first !in answers.value.chosen
                }.forEach { (key, path) ->
                    val text = look.texts[path]?.body.orEmpty()

                    val folder = folderChoice.of(
                        path.nameWithoutExtension,
                        text,
                        questions.folders
                    )

                    answers.update { it.copy(chosen = it.chosen + (key to folder)) }
                    onAnswer()
                }

            ModelLook.READY
        } catch (failure: LlmException) {
            ModelLook.FAILED
        }
    }

    private suspend fun check(fact: FactLine): Boolean = factCheck.contradicts(
        fact.line,
        fact.target.nameWithoutExtension,
        fact.excerpt
    )

    private fun questionsOf(look: VaultLook, kinds: Set<SuggestionKind>): Questions {
        val facts = if (SuggestionKind.CONTRADICTIONS in kinds) {
            factLines.of(look)
        } else {
            emptyList()
        }

        val folders = foldersOf(look)

        val shown = folders
            .keys
            .map { it.value }
            .sorted()
            .joinToString(",")

        val roots = if (SuggestionKind.FOLDERS in kinds) rootNotesOf(look) else emptyList()

        return Questions(
            facts.map {
                keyOf(fact = it) to it
            },
            roots.map {
                "${it.first.value}|${it.second}|$shown" to it.first
            },
            folders
        )
    }

    // The vault's folders, each by its notes' names, as the model is shown them.
    private fun foldersOf(look: VaultLook): Map<RelativePath, List<String>> = look
        .byFolder
        .mapValues { (_, notes) -> notes.map { it.file.path.nameWithoutExtension } }

    // The notes at the root but the daily notes, kept there by their date's name, with when they changed.
    private fun rootNotesOf(look: VaultLook) = look
        .written
        .filter {
            it.file.path.parent == null || it.file.path.parent
                ?.isRoot == true
        }.filter {
            look.dayOf(it.file.path) == null
        }.map {
            it.file.path to it.file.modifiedAt
        }

    private fun contradictionOf(fact: FactLine, look: VaultLook) = Suggestion.Contradiction(
        fact.source,
        fact.target,
        fact.line,
        look.texts[fact.source]
            ?.body
            .orEmpty()
            .lineNumberAt(fact.place.first),
        fact.place
    )

    // A line is asked again when it or the other note's lines on it change.
    private fun keyOf(fact: FactLine): String = "${fact.source.value}|${fact.target.value}|${fact.line}|${fact.excerpt}"

    data class Said(
        val suggestions: List<Suggestion>,
        val hasQuestions: Boolean
    )

    // What the model said, by question: whether two lines tell a fact differently, and a note's folder.
    private data class Answers(
        val checked: Map<String, Boolean> = emptyMap(),
        val chosen: Map<String, RelativePath?> = emptyMap()
    ) {
        fun onlyOf(questions: Questions): Answers {
            val facts = questions.facts.map { it.first }.toSet()
            val roots = questions.roots.map { it.first }.toSet()
            return Answers(checked.filterKeys { it in facts }, chosen.filterKeys { it in roots })
        }
    }

    private class Questions(
        val facts: List<Pair<String, FactLine>>,
        val roots: List<Pair<String, RelativePath>>,
        val folders: Map<RelativePath, List<String>>
    )
}
