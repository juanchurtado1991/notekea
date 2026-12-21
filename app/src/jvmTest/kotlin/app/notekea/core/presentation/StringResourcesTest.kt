package app.notekea.core.presentation

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The app's strings: every one in English is in the Spanish resources too, and no other. */
class StringResourcesTest {
    private fun namesIn(folder: String): Set<String> = NAME
        .findAll(input = File("$RESOURCES/$folder/strings.xml").readText())
        .map {
            it.groupValues[1]
        }
        .toSet()

    // The code review of 2026-12-11: chat_action_replaced and its Spanish twin were missing from values-es.
    @Test
    fun `the Spanish resources hold the same strings as the English ones`() {
        val english = namesIn(folder = "values")
        val spanish = namesIn(folder = "values-es")

        assertEquals(
            expected = emptySet<String>() to emptySet(),
            actual = (english - spanish) to (spanish - english)
        )
    }

    private companion object {
        const val RESOURCES = "src/commonMain/composeResources"
        val NAME = Regex(pattern = "<(?:string|plurals|string-array) name=\"([^\"]+)\"")
    }
}
