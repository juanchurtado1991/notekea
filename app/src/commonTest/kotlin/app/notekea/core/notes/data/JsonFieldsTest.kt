package app.notekea.core.notes.data

import kotlin.test.Test
import kotlin.test.assertEquals

class JsonFieldsTest {
    @Test
    fun `a field is replaced in place, added at the end, or written in a new object, the rest kept`() {
        val obsidian =
            "{\n  \"alwaysUpdateLinks\": true,\n  \"attachmentFolderPath\": \"Assets\",\n  \"theme\": \"moonstone\"\n}"

        assertEquals(
            listOf(
                "{\n  \"alwaysUpdateLinks\": true,\n  \"attachmentFolderPath\": \"files/img\",\n  \"theme\": \"moonstone\"\n}",
                "{\n  \"theme\": \"moonstone\",\n  \"attachmentFolderPath\": \"a \\\"b\\\"\"\n}",
                "{\n  \"folder\": \"Journal\"\n}",
                "{\n  \"folder\": \"Journal\"\n}"
            ),
            listOf(
                JsonFields.withText(
                    obsidian,
                    "attachmentFolderPath",
                    "files/img"
                ),
                JsonFields.withText(
                    "{\n  \"theme\": \"moonstone\"\n}",
                    "attachmentFolderPath",
                    "a \"b\""
                ),
                JsonFields.withText("", "folder", "Journal"),
                JsonFields.withText("{}", "folder", "Journal")
            )
        )
    }

    @Test
    fun `a field holding an object or a list is replaced whole, and one inside another object is not it`() {
        val nested = "{\"view\": {\"folder\": \"A\"}, \"format\": [\"x\", {\"y\": 1}], \"last\": \"}\"}"

        assertEquals(
            listOf(
                "{\"view\": \"new\", \"format\": [\"x\", {\"y\": 1}], \"last\": \"}\"}",
                "{\"view\": {\"folder\": \"A\"}, \"format\": \"new\", \"last\": \"}\"}",
                "{\"view\": {\"folder\": \"A\"}, \"format\": [\"x\", {\"y\": 1}], \"last\": \"new\"}",
                nested.dropLast(1) + ",\n  \"folder\": \"new\"\n}"
            ),
            listOf("view", "format", "last", "folder").map { JsonFields.withText(nested, it, "new") }
        )
    }

    @Test
    fun `a file cut half way, or that is no object, is not written`() {
        val cut = listOf("{\n  \"theme\": \"moon", "{ \"a\": 1,", "[1]", "null", "{} {}", "{\"a\": {\"b\": 1}")
        val broken = listOf("{\"folder\": }", "{\"folder\":, \"a\": 1}", "{: 1}", "{:}")

        assertEquals((cut + broken).map { null }, (cut + broken).map { JsonFields.withText(it, "folder", "Journal") })
    }
}
