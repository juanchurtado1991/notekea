package app.notekea.settings.domain

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.settings.domain.SettingsPlace
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The setting a question is about, as the chat model picks it, or none. */
class FindSettingUseCaseTest {
    private val model = FakeLlmEngine()
    private val findSetting = FindSettingUseCase(model)

    // German was in no list of words: a question in it lit nothing.
    @Test
    fun `a question in any language opens the setting the model picks, each offered with what it does`() = runTest {
        model.reply = { "{\n  \"setting\": \"SYNC_TOKEN\"\n}" }

        val found = findSetting("Wo trage ich das Zugriffstoken ein?")
        val messages = model.generated.single()
        val offered = messages.first().text

        assertEquals(
            SettingsPlace.SYNC_TOKEN to emptyList<SettingsPlace>(),
            found to SettingsPlace.entries.filterNot { "${it.name}: ${it.about}" in offered }
        )
    }

    @Test
    fun `a question about no setting, an answer that is none and a model that fails show none`() = runTest {
        model.reply = { """{"setting":"NONE"}""" }
        val none = findSetting("what can you do?")
        model.reply = { """{"setting":"SYNC_KEY"}""" }
        val unknown = findSetting("the token")
        model.failure = LlmError.NoModel

        assertEquals(listOf(null, null, null), listOf(none, unknown, findSetting("the token")))
    }

    @Test
    fun `nothing to ask asks no model`() = runTest {
        findSetting(" ")

        assertEquals(0, model.generated.size)
    }
}
