package app.notekea.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A pipe, star or bracket anywhere in a cut's or a trim's arguments is read ([ReadShapes.marksOf]): every literal and
 * name in them counts by its value, a call's trailing lambda too. Whole files, so a value's place counts.
 */
class ArgumentMarksTest {
    // The twentieth to twenty-second reviews: a mark in an `if`, `when` or elvis, a call on a constant, a template,
    // a trailing lambda; since the twenty-second no constant is trusted for its name (a value's own pipe is kept
    // apart by name in [MarkdownGrammarTest]).
    @Test
    fun `a mark is read wherever the arguments hold it`() {
        val missed = READS.filter { copiesOf(source = it).isEmpty() }
        assertEquals(expected = emptyList(), actual = missed)
        val flagged = NOT_READS.filter { copiesOf(source = it).isNotEmpty() }
        assertEquals(expected = emptyList(), actual = flagged)
    }

    // The twenty-first review: a word after a bang (`!inside`) is no `!in`.
    @Test
    fun `a bang before a word that starts with in is no negated in`() {
        val texts =
            KotlinSource(source = "val a = !inside && x !in y && b!=c ?: d").tokens.map { it.text }

        assertEquals(
            expected = listOf("val", "a", "=", "!", "inside", "&&", "x", "!in", "y", "&&", "b", "!=", "c", "?:", "d"),
            actual = texts
        )
    }

    private fun copiesOf(source: String): List<GrammarCopy> =
        GrammarCopies(source = "package app.p\n$source", core = CORE).copies()

    private companion object {
        val CORE = FileConstants.of(
            sources = listOf(
                "package app.ext\nobject Rows {\n    const val SEPARATOR = \"|\"\n    const val PIPE = \"|\"\n" +
                    "    const val CELL_SEPARATOR = \"\$PIPE\"\n}",
                "package app.ext\nconst val TOP_SEPARATOR = \"|\"",
                "package app.notekea.core.domain.markdown.sub\nobject SubSyntax {\n" +
                    "    const val CELL_SEPARATOR = \"|\"\n}",
                "package app.notekea.core.domain.markdown\nobject MarkdownSyntax {\n" +
                    "    const val TABLE_COLUMN = \"|\"\n}"
            )
        )

        val READS = listOf(
            "import app.ext.Rows.PIPE as CELL_SEPARATOR\n" +
                "fun f(l: String) = l.split(CELL_SEPARATOR)",
            "import app.ext.Rows\nfun f(l: String) = l.split(Rows.CELL_SEPARATOR)",
            "import app.notekea.core.domain.markdown.sub.SubSyntax\n" +
                "fun f(l: String) = l.split(SubSyntax.CELL_SEPARATOR)",
            "typealias Sep = String\nobject A {\n    val SEPARATOR: Sep = \"|\"\n" +
                "    fun f(l: String) = l.split(SEPARATOR)\n}",
            "object A {\n    val fieldDelimiters = \"|\"\n" +
                "    fun f(l: String) = l.split(fieldDelimiters)\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n" +
                "    const val CELL_SEPARATOR = SEPARATOR\n" +
                "    fun f(l: String) = l.split(CELL_SEPARATOR)\n}",
            "object A {\n    const val PIPE = \"|\"\n" +
                "    const val CELL_SEPARATOR = \"\$PIPE\"\n" +
                "    fun f(l: String) = l.split(CELL_SEPARATOR)\n}",
            "import app.notekea.core.domain.markdown.MarkdownSyntax\nobject A {\n" +
                "    const val CELL_SEPARATOR = \"\${MarkdownSyntax.TABLE_COLUMN}\"\n" +
                "    fun f(l: String) = l.split(CELL_SEPARATOR)\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split(\"\$SEPARATOR\")\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split(SEPARATOR.toString())\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split(SEPARATOR.repeat(1))\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split(SEPARATOR.repeat(2))\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split(SEPARATOR.plus(\"\"))\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split((SEPARATOR))\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split(SEPARATOR + \"\")\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split(SEPARATOR, \"|\")\n}",
            "class A(l: String) {\n    init {\n        val separator = \"|\"\n" +
                "        println(l.split(separator))\n    }\n}",
            "class A(l: String) {\n    init {\n        val pipe = \"|\"\n" +
                "        println(l.split(pipe))\n    }\n}",
            "class A(l: String) {\n    val cells = l.let {\n        val separator = \"|\"\n" +
                "        it.split(separator)\n    }\n}",
            "class A {\n    fun f(l: String, k: Any = A::class) {\n" +
                "        val separator = \"|\"\n        println(l.split(separator))\n    }\n}",
            "class A {\n    fun f(l: String, k: Any = A::class) {\n        val pipe = \"|\"\n" +
                "        println(l.split(pipe))\n    }\n}",
            "class A {\n    val separator = \"|\"\n" +
                "    fun f(l: String) = l.split(separator)\n}",
            "class A {\n    fun f(l: String) = object {\n        val separator = \"|\"\n" +
                "        fun c() = l.split(separator)\n    }\n}",
            "class A {\n    fun f(l: String) = object {\n        val pipe = \"|\"\n" +
                "        fun c() = l.split(pipe)\n    }\n}",
            "object A {\n    fun f(l: String): List<String> {\n" +
                "        val SEPARATOR = \"|\"\n        return l.split(SEPARATOR)\n    }\n}",
            "fun f(l: String) = \"|\" !in l",
            "fun f(l: String) = if (\"|\" !in l) 1 else 2",
            "fun f(l: String) = !(\"|\" in l)",
            "fun f(l: String) = '|' in l",
            "fun f(l: String, x: Boolean) = l.split(when (x) { true -> \"|\" else -> \",\" })",
            "fun f(l: String, s: String?) = l.split(s ?: \"|\")",
            "fun f(l: String, x: Boolean) = l.split(if (x) { \"|\" } else { \",\" })",
            "fun f(l: String, a: Boolean, b: Boolean) = l.split(if (a) (if (b) \"x\" else \"|\") else \",\")",
            "fun f(l: String, a: Boolean, b: Boolean) = l.split(if (a) \",\" else if (b) \";\" else \"|\")",
            "fun f(l: String, a: Boolean) = l.substringBefore(if (a) \"|\" else \",\")",
            "fun f(l: String, a: Boolean) = l.substringBefore(delimiter = if (a) \"|\" else \",\")",
            "fun f(l: String, a: Boolean) = l.trim(if (a) '*' else ' ')",
            "object A {\n    const val PIPE = \"|\"\n" +
                "    fun f(l: String) = l.split(PIPE.ifEmpty { \",\" })\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split(SEPARATOR.let { it })\n}",
            "object A {\n    const val PIPE = \"|\"\n" +
                "    fun f(l: String) = l.split(PIPE.also { println(it) })\n}",
            "object A {\n    const val PIPE = \"|\"\n" +
                "    fun f(l: String, b: Boolean) = l.substringBefore(PIPE.takeIf { b } ?: \",\")\n" +
                "}",
            "import app.ext.Rows\nfun f(l: String) = l.split(Rows.PIPE.let { it })",
            "object A {\n    const val STAR = '*'\n" +
                "    fun f(l: String) = l.trim(STAR.let { it })\n}",
            "object A {\n    const val PIPE = \"|\"\n" +
                "    fun f(l: String) = PIPE.let { it } in l\n}",
            "fun f(l: String) = l.split(\"|\".let { it })",
            "fun f(l: String) = l.split(\"|\".also { println(it) })",
            "fun f(l: String) = l.split('|'.code.toChar())",
            "class A {\n    fun f(l: String): List<String> {\n        val SEPARATOR = \"|\"\n" +
                "        return l.split(SEPARATOR)\n    }\n    companion object {\n" +
                "        const val SEPARATOR = \"|\"\n    }\n}",
            "object Md {\n    val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split(SEPARATOR)\n}\nobject Ids {\n" +
                "    const val SEPARATOR = \"|\"\n}",
            "object A {\n    val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split(this.SEPARATOR)\n}",
            "fun f(l: String) = l.trimStart { it == '*' }",
            "object A {\n    val SEPARATOR: String\n        = \"|\"\n" +
                "    fun f(l: String) = l.split(SEPARATOR)\n}",
            "fun f(l: String) = l.trim { it == '[' || it == ']' }",
            // Separators the nineteenth to twenty-first reviews trusted by their name: read since the twenty-second.
            "import app.ext.Rows.SEPARATOR as S\nfun f(l: String) = l.split(S)",
            "import app.ext.Rows\nfun f(l: String) = l.split(Rows.SEPARATOR)",
            "import app.ext.TOP_SEPARATOR\nfun f(l: String) = l.split(TOP_SEPARATOR)",
            "object A {\n    object B {\n        const val SEPARATOR = \"|\"\n" +
                "        fun f(l: String) = l.split(SEPARATOR)\n    }\n}",
            "enum class E {\n    X;\n    fun f(l: String) = l.split(SEPARATOR)\n" +
                "    companion object {\n        private const val SEPARATOR = \"|\"\n    }\n}",
            "class C {\n    fun g() = 1\n    fun f(l: String) = l.split(SEPARATOR)\n" +
                "    private companion object {\n        private const val SEPARATOR = \"|\"\n" +
                "    }\n}",
            "class A {\n    fun kind() = A::class\n" +
                "    fun f(l: String) = l.split(SEPARATOR)\n    companion object {\n" +
                "        const val SEPARATOR = \"|\"\n    }\n}",
            "object A {\n    const val FIELD_SEPARATORS = \"|\"\n" +
                "    fun f(l: String) = l.split(FIELD_SEPARATORS)\n}",
            "const val SEPARATOR = \"|\"\nfun f(l: String) = l.split(SEPARATOR)",
            "val SEPARATOR = \"|\"\nfun f(l: String) = l.split(SEPARATOR)",
            "private const val SEPARATOR = \"|\"\n" +
                "fun f(l: String) = l.substringAfter(delimiter = SEPARATOR, missingDelimiterValue = \"\")",
            "object A {\n    const val SEPARATOR = '|'\n" +
                "    fun f(l: String) = l.split(SEPARATOR)\n}",
            "object A {\n    const val SEPARATOR = \"\"\"|\"\"\"\n" +
                "    fun f(l: String) = l.split(SEPARATOR)\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = SEPARATOR in l\n}",
            "object A {\n    const private val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split(SEPARATOR)\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n" +
                "    fun f(l: String) = l.split(this.SEPARATOR)\n}",
            // An `in` that opens a `when` branch reads the line before it: a false positive by design (none in
            // production), and the same rule reads a parenthesised `in` on its own line.
            "fun f(c: Char) = when (c) {\n    'x' -> \"|\"\n    !in \"abc\" -> \"a\"\n" +
                "    else -> \"b\"\n}",
            "fun f(c: Char) = when (c) {\n    'x' -> \"|\"\n    in \"abc\" -> \"a\"\n" +
                "    else -> \"b\"\n}",
            "fun f(c: Char) = when (c) {\n    'x' -> { \"|\" }\n    !in \"abc\" -> \"a\"\n" +
                "    else -> \"b\"\n}",
            "fun f(l: String) = (\"|\"\n    !in l)"
        )

        // Another value's member named like a constant, an argument's own name, a collection's member.
        val NOT_READS = listOf(
            "fun f(s: String) = when (s) {\n    \"x\" -> \"|\"\n" +
                "    !in listOf(\"a\", \"b\") -> \"a\"\n    else -> \"b\"\n}",
            "object A {\n    const val PIPE = \"|\"\n" +
                "    fun f(l: String, o: Holder) = l.split(o.PIPE)\n}",
            "object A {\n    const val PIPE = \"|\"\n" +
                "    fun f(l: String, o: Holder) = l.split(o.PIPE.ifBlank { \",\" })\n}",
            "fun f(l: String): List<String> {\n    val delimiter = \"|\"\n" +
                "    return l.split(delimiter = \",\")\n}",
            "fun f(l: String) = \"|\" in setOf(\"|\", \"x\")",
            "object A {\n    const val PIPE = \"|\"\n    fun f(l: String, o: Holder?) = l.split(o?.PIPE ?: \",\")\n}",
            "object A {\n    const val PIPE = \"|\"\n    fun f(l: String, o: Holder) = l.split(o::PIPE.get())\n}",
            // A list's markers trimmed only off a text's start, and only by kotlin.text's own trim.
            "fun f(l: String) = l.trimEnd('-', ' ')",
            "class Pad {\n    fun trimStart(vararg c: Char) = c.size\n    fun g() = trimStart('-', ' ')\n}"
        )
    }
}
