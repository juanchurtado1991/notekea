package app.notekea.shell.data.chat

import app.notekea.core.llm.domain.LlmError
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.settings.domain.SettingsTopic
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.answer.AnswerStep
import app.notekea.feature.chat.domain.language.SpokenLanguage
import app.notekea.feature.chat.domain.replies.AnswerHelpUseCase
import app.notekea.feature.chat.presentation.viewmodel.HelpShortcuts
import app.notekea.feature.settings.domain.SettingsHelpError
import app.notekea.feature.settings.domain.SettingsHelpExchange
import app.notekea.feature.settings.domain.SettingsHelpSource
import app.notekea.feature.settings.domain.SettingsHelpStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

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

    private fun errorOf(error: ChatError): SettingsHelpError = when ((error as? ChatError.Model)?.error) {
        LlmError.NoModel -> SettingsHelpError.NoModel
        LlmError.NotEnoughMemory -> SettingsHelpError.NotEnoughMemory
        LlmError.ModelTooLarge -> SettingsHelpError.ModelTooLarge
        LlmError.EngineFailed, null -> SettingsHelpError.ModelFailed
    }

    internal companion object {
        private const val AI_MODEL_TITLE =
            "AI model: the computer the chat needs, why it is slow, choose, download and delete it"
        private const val SYNC_TITLE =
            "Set up GitHub sync, step by step: the same notes on two computers, and where the token is kept"
        private const val ABOUT_TITLE = "Settings: keyboard shortcuts, version and updates, report a problem, licenses"

        fun titleOf(topic: SettingsTopic): String? = when (topic) {
            SettingsTopic.GENERAL -> "Settings, General: the app's language and what shows at startup"
            SettingsTopic.APPEARANCE -> "Color theme and appearance: light, dark, less motion"
            SettingsTopic.EDITOR -> "Settings, Editor: text size and line width"
            SettingsTopic.PROPERTIES -> "Settings, Properties: those of every new note, new ones, statuses"
            SettingsTopic.FILES -> "Settings, Files: the folders of attachments, daily notes and templates"
            SettingsTopic.AI_MODEL -> AI_MODEL_TITLE
            SettingsTopic.CHAT_MEMORY -> "Settings, Chat memory: turn it off, your country and currency, forget"
            SettingsTopic.SUGGESTIONS -> null
            SettingsTopic.SYNC -> SYNC_TITLE
            SettingsTopic.SHORTCUTS, SettingsTopic.ABOUT -> ABOUT_TITLE
        }
    }
}
