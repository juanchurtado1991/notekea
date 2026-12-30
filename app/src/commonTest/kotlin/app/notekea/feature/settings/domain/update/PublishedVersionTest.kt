package app.notekea.feature.settings.domain.update

import kotlin.test.Test
import kotlin.test.assertEquals

class PublishedVersionTest {
    @Test
    fun `a version is read with or without its v, and anything else is none`() {
        val texts = listOf("v1.2.3", "1.2.3", "m5-rc1", "development", "v1.2", "v1.2.3-beta", "", "v99999999999.0.0")

        assertEquals(
            listOf("1.2.3", "1.2.3") + List(6) { null },
            texts.map { PublishedVersion.of(it)?.toString() }
        )
    }
}
