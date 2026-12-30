package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.answer.AnswerStep
import app.notekea.feature.chat.domain.language.SpokenLanguage
import app.notekea.feature.chat.domain.replies.AnswerHelpUseCase
import app.notekea.feature.chat.domain.replies.ConverseUseCase
import app.notekea.feature.chat.domain.replies.DescribeVaultUseCase
import kotlinx.coroutines.flow.Flow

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
