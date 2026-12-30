package app.notekea.core.presentation

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class StringResourcesTest {
    private fun namesIn(folder: String): Set<String> = NAME
        .findAll(input = File("$RESOURCES/$folder/strings.xml").readText())
        .map {
            it.groupValues[1]
        }.toSet()

    @Test
    fun `the Spanish resources hold the same strings as the English ones`() {
        val english = namesIn("values")
        val spanish = namesIn("values-es")

        assertEquals(emptySet<String>() to emptySet(), (english - spanish) to (spanish - english))
    }

    private companion object {
        const val RESOURCES = "src/commonMain/composeResources"
        val NAME = Regex("<(?:string|plurals|string-array) name=\"([^\"]+)\"")
    }
}
