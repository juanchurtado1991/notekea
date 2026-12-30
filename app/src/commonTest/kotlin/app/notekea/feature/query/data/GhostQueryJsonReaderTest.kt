package app.notekea.feature.query.data

import app.notekea.feature.query.domain.QueryCondition
import app.notekea.feature.query.domain.QueryFilter
import app.notekea.feature.query.domain.VaultQuery
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GhostQueryJsonReaderTest {
    private val reader = GhostQueryJsonReader()

    @Test
    fun `a filter with an unknown condition fails the query`() {
        val json = """{"filters":[{"property":"rating","condition":"more than","value":"3"},""" +
            """{"property":"status","condition":"is not","value":"done"}]}"""

        assertNull(reader.read(json))
    }

    @Test
    fun `conditions are read whatever their case and spacing`() {
        val json = """{"filters":[{"property":"due","condition":"Is  Empty","value":""}]}"""

        assertEquals(VaultQuery(listOf(QueryFilter(QueryCondition.IS_EMPTY, "due"))), reader.read(json))
    }
}
