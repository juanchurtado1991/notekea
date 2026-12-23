package app.notekea.shell.data.chat

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.domain.replies.AnswerHelpUseCase
import app.notekea.chat.presentation.viewmodel.HelpShortcuts
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.settings.domain.SettingsTopic
import app.notekea.settings.domain.SettingsHelpError
import app.notekea.settings.domain.SettingsHelpExchange
import app.notekea.settings.domain.SettingsHelpSource
import app.notekea.settings.domain.SettingsHelpStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

/**
 * Ask about Settings, built on the chat's help ([AnswerHelpUseCase]): the guide's topic on the open section is always
 * read, beside the ones the question names.
 */
class SettingsHelpFromGuide(
    private val answerHelp: AnswerHelpUseCase,
    private val conventions: PlatformConventions
) : SettingsHelpSource {
    override fun answer(
        question: String,
        topic: SettingsTopic,
        history: List<SettingsHelpExchange>
    ): Flow<SettingsHelpStep> {
        val earlier = history.map { ChatExchange(it.question, it.reply) }

        return answerHelp(
            question = question,
            request = question,
            history = earlier,
            shortcuts = HelpShortcuts.of(conventions),
            language = SpokenLanguage.inChat(question, earlier),
            opened = titleOf(topic)
        ).mapNotNull { step -> stepOf(step) }
    }

    private fun stepOf(step: AnswerStep): SettingsHelpStep? = when (step) {
        is AnswerStep.Writing -> SettingsHelpStep.Reply(step.text)
        is AnswerStep.Done -> SettingsHelpStep.Reply(step.answer.text)
        is AnswerStep.Failed -> SettingsHelpStep.Failed(errorOf(step.error))
        else -> null
    }

    private fun errorOf(error: ChatError): SettingsHelpError = when {
        error is ChatError.Model && error.error == LlmError.NoModel -> SettingsHelpError.NoModel
        else -> SettingsHelpError.ModelFailed
    }

    internal companion object {
        private const val ABOUT_TITLE = "Settings: keyboard shortcuts, version, diagnostics, licenses"

        /** The title of the guide's topic on the section [topic], read whatever the question says; null for none. */
        fun titleOf(topic: SettingsTopic): String? = when (topic) {
            SettingsTopic.GENERAL -> "Settings, General: the app's language and what shows at startup"
            SettingsTopic.APPEARANCE -> "Color theme and appearance: light, dark, less motion"
            SettingsTopic.EDITOR -> "Settings, Editor: text size and line width"
            SettingsTopic.PROPERTIES -> "Settings, Properties: those of every new note, new ones, statuses"
            SettingsTopic.FILES -> "Settings, Files: the folders of attachments, daily notes and templates"
            SettingsTopic.AI_MODEL -> "AI model: choose, download and delete it"
            SettingsTopic.CHAT_MEMORY -> "Settings, Chat memory: turn it off, your country and currency, forget"
            SettingsTopic.SUGGESTIONS -> null
            SettingsTopic.SYNC -> "Set up GitHub sync, step by step"
            SettingsTopic.SHORTCUTS, SettingsTopic.ABOUT -> ABOUT_TITLE
        }
    }
}
