package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.replies.AnswerHelpUseCase
import app.notekea.chat.domain.replies.ConverseUseCase
import app.notekea.chat.domain.replies.DescribeVaultUseCase
import app.notekea.core.notes.domain.NoteEntry
import kotlinx.coroutines.flow.Flow

/**
 * How the chat replies once it knows what was asked, for [ChatViewModel]: talk ([ConverseUseCase]), how to use the
 * app ([AnswerHelpUseCase], with the [shortcuts] of this system), or what the vault holds ([DescribeVaultUseCase]).
 */
internal class ChatReplies(
    private val vaultPath: String,
    private val converse: ConverseUseCase,
    private val answerHelp: AnswerHelpUseCase,
    private val describeVault: DescribeVaultUseCase,
    private val shortcuts: Map<String, String>,
    private val context: ChatContext,
    private val host: ChatHost
) {
    fun stepsFor(
        reply: ChatReply,
        message: String,
        history: List<ChatExchange>,
        notes: Collection<NoteEntry>
    ): Flow<AnswerStep> {
        val language = SpokenLanguage.inChat(message, history)

        return when (reply) {
            is ChatReply.Talk -> {
                converse(
                    message,
                    history,
                    vaultPath,
                    notes.firstOrNull { it.file.path == reply.note },
                    language,
                    context.todayIn(notes),
                    host.working?.described(),
                    notes
                )
            }

            is ChatReply.Help -> {
                answerHelp(
                    message,
                    reply.request,
                    history,
                    shortcuts,
                    language,
                    read = reply.topics
                )
            }

            ChatReply.Overview -> {
                describeVault(
                    message,
                    vaultPath,
                    notes,
                    language
                )
            }
        }
    }
}
