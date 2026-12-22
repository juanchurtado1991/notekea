package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.context.WorkContext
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
    private val todayIn: (Collection<NoteEntry>) -> String,
    private val working: () -> WorkContext?
) {
    /** The steps of the reply to [message]. */
    fun stepsFor(
        reply: ChatReply,
        message: String,
        history: List<ChatExchange>,
        notes: Collection<NoteEntry>
    ): Flow<AnswerStep> = repliedIn(
        reply,
        message,
        history,
        notes,
        SpokenLanguage.inChat(message, history)
    )

    private fun repliedIn(
        reply: ChatReply,
        message: String,
        history: List<ChatExchange>,
        notes: Collection<NoteEntry>,
        language: String?
    ): Flow<AnswerStep> = when (reply) {
        is ChatReply.Talk -> {
            converse(
                message,
                history,
                vaultPath,
                notes.firstOrNull { it.file.path == reply.note },
                language,
                todayIn(notes),
                working()?.described(),
                notes
            )
        }

        is ChatReply.Help -> {
            answerHelp(
                message,
                reply.request,
                history,
                shortcuts,
                language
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
