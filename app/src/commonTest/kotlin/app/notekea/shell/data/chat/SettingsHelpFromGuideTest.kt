package app.notekea.shell.data.chat

import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.settings.domain.SettingsTopic
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.replies.AnswerHelpUseCase
import app.notekea.feature.chat.domain.replies.HelpGuide
import app.notekea.feature.settings.domain.SettingsHelpError
import app.notekea.feature.settings.domain.SettingsHelpStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class SettingsHelpFromGuideTest {
    private val engine = FakeLlmEngine()

    private val helper = SettingsHelpFromGuide(
        AnswerHelpUseCase(engine, { HelpGuide.of(GUIDE) }, GhostModelJson()),
        PreviewPlatformConventions.linux
    )

    @Test
    fun `a question on a token reads the setup steps, and is answered in Spanish`() = runTest {
        engine.reply = { "Una llave." }

        val steps = helper
            .answer("¿qué es eso?", SettingsTopic.SYNC, emptyList())
            .toList()

        val prompt = engine.generated.last().joinToString { it.text }

        assertEquals(
            listOf<Any?>(SettingsHelpStep.Reply("Una llave."), true, false, true),
            listOf(
                steps.last(),
                SETUP_STEP in prompt,
                OTHER_TOPIC in prompt,
                "Spanish" in prompt
            )
        )
    }

    @Test
    fun `without a model it says so`() = runTest {
        engine.failure = LlmError.NoModel

        assertEquals(
            SettingsHelpStep.Failed(SettingsHelpError.NoModel),
            helper
                .answer(
                    "what is a token?",
                    SettingsTopic.SYNC,
                    emptyList()
                ).toList()
                .last()
        )
    }

    @Test
    fun `a model that does not fit is not told as one that failed`() = runTest {
        val errors = listOf(LlmError.NotEnoughMemory, LlmError.ModelTooLarge).map {
            engine.failure = it
            helper.answer("what is a token?", SettingsTopic.SYNC, emptyList()).toList().last()
        }

        assertEquals(
            listOf<SettingsHelpStep>(
                SettingsHelpStep.Failed(SettingsHelpError.NotEnoughMemory),
                SettingsHelpStep.Failed(SettingsHelpError.ModelTooLarge)
            ),
            errors
        )
    }

    private companion object {
        const val SETUP_STEP = "Make a free account at github.com."
        const val OTHER_TOPIC = "Bold text"

        val GUIDE =
            """
            # Make text bold
            $OTHER_TOPIC with {bold}.

            # ${SettingsHelpFromGuide.titleOf(SettingsTopic.SYNC)}
            1. $SETUP_STEP
            """.trimIndent()
    }
}
