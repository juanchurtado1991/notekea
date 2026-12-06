package app.notekea.suggestions.domain

import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.notes.domain.RelativePath

/**
 * The folder a note belongs in, chosen by the model among the vault's folders, each shown by a few of its notes'
 * names: the code lists them and reads a number back, the model only chooses; none when no folder fits well, or
 * when asked again with the folders the other way round it chooses another (measured: 77 % right once, 84 % twice).
 */
class FolderChoice(private val llmEngine: LlmEngine) {
    suspend fun of(
        title: String,
        text: String,
        folders: Map<RelativePath, List<String>>
    ): RelativePath? {
        if (folders.isEmpty()) return null

        val first = chosen(
            title = title,
            text = text,
            listed = folders.entries.toList()
        )

        if (first == null) return null

        val second = chosen(
            title = title,
            text = text,
            listed = folders.entries.toList().reversed()
        )

        return first.takeIf { it == second }
    }

    private suspend fun chosen(
        title: String,
        text: String,
        listed: List<Map.Entry<RelativePath, List<String>>>
    ): RelativePath? {
        val choices = listed.mapIndexed { index, (folder, names) ->
            "${index + 1}. ${folder.value} (notes: ${names.take(n = EXAMPLES).joinToString(separator = ", ")})"
        }

        val question = "A note titled \"$title\":\n\n${text.take(n = MOST_CHARACTERS)}\n\n" +
            "Folders of the vault:\n${choices.joinToString(separator = "\n")}\n\n" +
            "In which folder does this note belong, with notes like it? Answer only the folder's number, " +
            "or 0 when none fits well."

        val reply = ReplyText.of(
            llmEngine = llmEngine,
            messages = listOf(ChatMessage(role = ChatRole.USER, text = question)),
            options = GenerationOptions(maxTokens = MOST_TOKENS, temperature = 0f)
        )

        val number = NUMBER.find(input = reply)?.value?.toIntOrNull() ?: return null
        return listed.getOrNull(index = number - 1)?.key
    }

    private companion object {
        const val EXAMPLES = 4
        const val MOST_CHARACTERS = 1_500
        const val MOST_TOKENS = 8
        val NUMBER = Regex(pattern = "\\d+")
    }
}
