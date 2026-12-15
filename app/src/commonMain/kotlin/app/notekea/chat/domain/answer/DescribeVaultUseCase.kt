package app.notekea.chat.domain.answer

import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.language.inLanguage
import app.notekea.chat.domain.prompt.OverviewKind
import app.notekea.chat.domain.prompt.OverviewPrompt
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * What the person asks of the whole vault, in the question's language: what it holds or how its folders could be, told
 * from its map ([OverviewPrompt]), or how it could be better, told from what the app finds in it ([VaultFindings]).
 */
class DescribeVaultUseCase(
    private val llmEngine: LlmEngine,
    private val noteTextCache: NoteTextCache,
    private val vaultFindings: VaultFindings
) {
    operator fun invoke(
        question: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        language: String? = null
    ): Flow<AnswerStep> = flow {
        val asked = kindOf(question = question)

        // A layout of one folder is told from that folder's notes alone: given the whole map, the 12B laid out every
        // folder, whatever its prompt said (suite3 33).
        val folder = if (asked == OverviewKind.FOLDERS) {
            namedFolder(question = question, notes = notes)
        } else {
            null
        }

        val kind = if (folder == null) asked else OverviewKind.ONE_FOLDER

        val told = folder?.let { inside ->
            notes.filter { isIn(note = it, folder = inside) }
        } ?: notes

        val messages = if (kind == OverviewKind.BETTER) {
            OverviewPrompt.messages(
                question = question,
                kind = kind,
                notes = notes,
                found = foundIn(vaultPath = vaultPath, notes = notes)
            )
        } else {
            OverviewPrompt.messages(
                question = question,
                kind = kind,
                notes = told,
                texts = textsOf(vaultPath = vaultPath, notes = told)
            )
        }.inLanguage(language = language)

        // Room for what it is given told again: an overview giving each note's first words was cut short at 600 tokens,
        // in the middle of its recipes (held-out 12, batch 18p). Never past the context less the prompt itself.
        val givenTokens = messages.first().text.length / CHARS_PER_TOKEN
        val prompt = messages.joinToString(separator = "\n") { it.text }
        val context = ModelProfile.of(llmEngine = llmEngine).contextTokens
        val room = context - llmEngine.countTokens(text = prompt)
        val most = room.coerceAtLeast(minimumValue = MAX_TOKENS)

        val options = GenerationOptions(
            maxTokens = (MAX_TOKENS + givenTokens).coerceAtMost(maximumValue = most),
            temperature = 0f
        )

        // Only a layout sends notes anywhere, and none of its lines sends one where it is.
        val kept: (String) -> String = if (kind == OverviewKind.FOLDERS) {
            LayoutLines(notes = notes)::kept
        } else {
            { it }
        }

        emitAll(
            streamedReply(
                llmEngine = llmEngine,
                messages = messages,
                options = options,
                kept = kept
            )
        )
    }

    // Asked apart, a short reply: a model that fails here fails again at the answer, which says so.
    private suspend fun kindOf(question: String): OverviewKind = try {
        val reply = ReplyText.of(
            llmEngine = llmEngine,
            messages = OverviewKind.messagesOf(question = question),
            options = GenerationOptions(
                maxTokens = KIND_TOKENS,
                temperature = 0f,
                jsonSchema = OverviewKind.SCHEMA
            )
        )

        OverviewKind.of(reply = reply)
    } catch (_: LlmException) {
        OverviewKind.SUMMARY
    }

    // The one folder of the vault [question] names, by its path or its own name; null for none or several.
    private fun namedFolder(question: String, notes: Collection<NoteEntry>): String? {
        val words = wordsOf(text = question)

        val named = notes
            .mapNotNull {
                it.file.path.parent?.takeUnless { folder -> folder.isRoot }?.value
            }
            .distinct()
            .filter { folder ->
                wordsOf(text = folder.substringAfterLast(delimiter = '/')) in words
            }

        return named.singleOrNull()
    }

    private fun isIn(note: NoteEntry, folder: String): Boolean =
        note.file.path.value.startsWith(prefix = "$folder/")

    // Between spaces, so a name is found only as whole words.
    private fun wordsOf(text: String): String = TextFolder
        .fold(text = text)
        .lowercase()
        .split(NOT_WORD)
        .filter { it.isNotEmpty() }
        .joinToString(separator = " ", prefix = " ", postfix = " ")

    // "resúmeme todo el vault" was told from the names alone, "they seem to be recipes" (fresh 19, 2026-12-13).
    private suspend fun textsOf(
        vaultPath: String,
        notes: Collection<NoteEntry>
    ): Map<RelativePath, String> {
        val said = OverviewPrompt.saidNotes(notes = notes)
        if (said.size > OverviewPrompt.MOST_SAID) return emptyMap()

        return noteTextCache
            .textsOf(vaultPath = vaultPath, notes = said)
            .mapValues { it.value.body }
    }

    private suspend fun foundIn(vaultPath: String, notes: Collection<NoteEntry>): List<String> {
        if (notes.size > VaultFindings.MOST_NOTES) return emptyList()
        val texts = noteTextCache.textsOf(vaultPath = vaultPath, notes = notes)
        return vaultFindings.of(vaultPath = vaultPath, notes = notes, texts = texts)
    }

    private companion object {
        const val MAX_TOKENS = 600
        const val KIND_TOKENS = 24
        val NOT_WORD = Regex(pattern = "[^\\p{L}\\p{N}]+")
        const val CHARS_PER_TOKEN = 4
    }
}
