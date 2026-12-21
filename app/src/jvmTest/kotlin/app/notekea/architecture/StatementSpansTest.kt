package app.notekea.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A statement goes on past a line that a joiner ends or that opens with one ([SourceValues.statementEnd]): a copy is
 * named by the declaration it is in, and a constant holds the whole value.
 */
class StatementSpansTest {
    // The twenty-second review: each joiner and continuing word, so none can go unseen.
    @Test
    fun `a copy on a statement's next line is named by its declaration`() {
        val named = SPANS.map { code ->
            GrammarCopies(
                source = "package app.p\n$code",
                core = emptyMap()
            ).copies().map { it.declaration }
        }

        assertEquals(
            expected = SPANS.map { listOf("cells") },
            actual = named
        )
    }

    @Test
    fun `a constant set over lines, or typed, holds its whole value`() {
        val missed = VALUES.filter { code ->
            GrammarCopies(source = "package app.p\n$code", core = emptyMap()).copies().isEmpty()
        }

        assertEquals(expected = emptyList(), actual = missed)
    }

    @Test
    fun `an assignment to another value's member declares no constant`() {
        val code = "fun f(l: String, sep: String, o: Row) {\n    o.sep = \"|\"\n    l.split(sep)\n}"
        val copies = GrammarCopies(source = "package app.p\n$code", core = emptyMap()).copies()
        assertEquals(expected = emptyList(), actual = copies)
    }

    private companion object {
        val SPANS = listOf(
            "val cells = \"a\" +\n    \"b\".split(\"|\")",
            "val cells =\n    \"b\".split(\"|\")",
            "val cells = listOf(\n    \"b\".split(\"|\"))",
            "val cells = listOf(1,\n    \"b\".split(\"|\"))",
            "val cells = \"b\".\n    split(\"|\")",
            "val cells = s?.\n    split(\"|\")",
            "val cells = a &&\n    \"b\".split(\"|\").isEmpty()",
            "val cells = a ||\n    \"b\".split(\"|\").isEmpty()",
            "val cells = s ?:\n    \"b\".split(\"|\")",
            "val cells: (String) ->\n    List<String> = { \"b\".split(\"|\") }",
            "fun <A,\n    B> cells(): List<String> = \"b\".split(\"|\")",
            "val cells = \"b\"\n    .split(\"|\")",
            "val cells = s\n    ?.split(\"|\")",
            "val cells = \"a\"\n    + \"b\".split(\"|\")",
            "val cells = a\n    && \"b\".split(\"|\").isEmpty()",
            "val cells = a\n    || \"b\".split(\"|\").isEmpty()",
            "val cells = s\n    ?: \"b\".split(\"|\")",
            "val cells = if (a) listOf()\nelse \"b\".split(\"|\")",
            "val cells = try {\n    1\n}\ncatch (e: Exception) {\n    \"b\".split(\"|\")\n}",
            "val cells = try {\n    1\n}\nfinally {\n    \"b\".split(\"|\")\n}",
            "val cells = run\n{ \"b\".split(\"|\") }",
            "val cells = listOf(\n    1\n).map { \"b\".split(\"|\") }",
            "val cells = arrayOf(listOf(1))[\n    0\n].map { \"b\".split(\"|\") }",
            "val cells = run {\n    1\n}.let { \"b\".split(\"|\") }",
            "fun cells()\n    : List<String> = \"b\".split(\"|\")"
        )

        val VALUES = listOf(
            "val MARK = \"#\" +\n    \" \"\nfun f(l: String) = l.startsWith(MARK)",
            "val SEPARATOR: String? = \"|\"\nfun f(l: String) = l.split(SEPARATOR!!)",
            "val MARK get() = \"# \"\nfun f(l: String) = l.startsWith(MARK)"
        )
    }
}
