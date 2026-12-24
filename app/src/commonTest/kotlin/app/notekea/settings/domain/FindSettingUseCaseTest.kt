package app.notekea.settings.domain

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.settings.domain.SettingsPlace
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The setting a text is about, as the chat model picks it: only among the ones offered, or none. */
class FindSettingUseCaseTest {
    private val model = FakeLlmEngine()
    private val findSetting = FindSettingUseCase(model)

    // German was in no list of words: a question in it lit nothing.
    @Test
    fun `a question in any language opens the setting the model picks, each offered with what it does`() = runTest {
        model.reply = { "{\n  \"setting\": \"SYNC_TOKEN\"\n}" }

        val found = findSetting("Wo trage ich das Zugriffstoken ein?")
        val offered = model.generated.single().first().text

        assertEquals(
            SettingsPlace.SYNC_TOKEN to emptyList<SettingsPlace>(),
            found to SettingsPlace.entries.filterNot { "${it.name}: ${it.about}" in offered }
        )
    }

    @Test
    fun `a text about no setting, one not offered and a model that fails show none`() = runTest {
        model.reply = { """{"setting":"NONE"}""" }
        val none = findSetting("what can you do?")
        model.reply = { """{"setting":"SYNC_TOKEN"}""" }
        val notOffered = findSetting("the token", listOf(SettingsPlace.APPEARANCE_MODE))
        model.failure = LlmError.NoModel

        assertEquals(listOf(null, null, null), listOf(none, notOffered, findSetting("the token")))
    }

    @Test
    fun `nothing to ask, or no setting to offer, asks no model`() = runTest {
        findSetting(" ")
        findSetting("the tips", emptyList())

        assertEquals(0, model.generated.size)
    }
}
