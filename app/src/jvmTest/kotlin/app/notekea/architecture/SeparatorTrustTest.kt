package app.notekea.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A pipe, star or bracket anywhere in a cut's or a trim's arguments is read ([ReadShapes.marksOf]); only a trusted
 * separator's name given alone is not ([ReadShapes.isTrustedSeparator]). Whole files, so a value's place counts.
 */
class SeparatorTrustTest {
    // The twentieth review: a mark in an `if`, `when` or elvis, a call on a separator, a separator no constant, or
    // one set to a template were trusted or missed; `!in` was no search.
    @Test
    fun `a mark is read wherever the arguments hold it, a separator's name alone aside`() {
        val missed = READS.filter { copiesOf(source = it).isEmpty() }
        assertEquals(expected = emptyList(), actual = missed)
        val flagged = SEPARATORS.filter { copiesOf(source = it).isNotEmpty() }
        assertEquals(expected = emptyList(), actual = flagged)
    }

    // The twenty-first review: a word after a bang (`!inside`) is no `!in`.
    @Test
    fun `a bang before a word that starts with in is no negated in`() {
        val texts = KotlinSource(source = "val a = !inside && x !in y").tokens.map { it.text }

        assertEquals(
            expected = listOf("val", "a", "=", "!", "inside", "&&", "x", "!in", "y"),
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
                    "    const val TABLE_COLUMN = \"|\"\n}",
                "package app.ext\nclass Outer {\n    class Inner {\n        companion object {\n            const val SEPARATOR = \"|\"\n        }\n    }\n    object Nested {\n        const val SEPARATOR = \"|\"\n    }\n}",
                "package app.ext\nobject Md {\n    val SEPARATOR = \"|\"\n}\nobject Ids {\n    const val SEPARATOR = \"|\"\n}"
            )
        )

        val READS = listOf(
            "import app.ext.Rows.PIPE as CELL_SEPARATOR\nfun f(l: String) = l.split(CELL_SEPARATOR)",
            "import app.ext.Rows\nfun f(l: String) = l.split(Rows.CELL_SEPARATOR)",
            "import app.notekea.core.domain.markdown.sub.SubSyntax\nfun f(l: String) = l.split(SubSyntax.CELL_SEPARATOR)",
            "typealias Sep = String\nobject A {\n    val SEPARATOR: Sep = \"|\"\n    fun f(l: String) = l.split(SEPARATOR)\n}",
            "object A {\n    val fieldDelimiters = \"|\"\n    fun f(l: String) = l.split(fieldDelimiters)\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n    const val CELL_SEPARATOR = SEPARATOR\n" +
                "    fun f(l: String) = l.split(CELL_SEPARATOR)\n}",
            "object A {\n    const val PIPE = \"|\"\n    const val CELL_SEPARATOR = \"\$PIPE\"\n" +
                "    fun f(l: String) = l.split(CELL_SEPARATOR)\n}",
            "import app.notekea.core.domain.markdown.MarkdownSyntax\nobject A {\n" +
                "    const val CELL_SEPARATOR = \"\${MarkdownSyntax.TABLE_COLUMN}\"\n" +
                "    fun f(l: String) = l.split(CELL_SEPARATOR)\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n    fun f(l: String) = l.split(\"\$SEPARATOR\")\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n    fun f(l: String) = l.split(SEPARATOR.toString())\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n    fun f(l: String) = l.split(SEPARATOR.repeat(1))\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n    fun f(l: String) = l.split(SEPARATOR.repeat(2))\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n    fun f(l: String) = l.split(SEPARATOR.plus(\"\"))\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n    fun f(l: String) = l.split((SEPARATOR))\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n    fun f(l: String) = l.split(SEPARATOR + \"\")\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n    fun f(l: String) = l.split(SEPARATOR, \"|\")\n}",
            "class A(l: String) {\n    init {\n        val separator = \"|\"\n        println(l.split(separator))\n    }\n}",
            "class A(l: String) {\n    init {\n        val pipe = \"|\"\n        println(l.split(pipe))\n    }\n}",
            "class A(l: String) {\n    val cells = l.let {\n        val separator = \"|\"\n" +
                "        it.split(separator)\n    }\n}",
            "class A {\n    fun f(l: String, k: Any = A::class) {\n        val separator = \"|\"\n" +
                "        println(l.split(separator))\n    }\n}",
            "class A {\n    fun f(l: String, k: Any = A::class) {\n        val pipe = \"|\"\n" +
                "        println(l.split(pipe))\n    }\n}",
            "class A {\n    val separator = \"|\"\n    fun f(l: String) = l.split(separator)\n}",
            "class A {\n    fun f(l: String) = object {\n        val separator = \"|\"\n" +
                "        fun c() = l.split(separator)\n    }\n}",
            "class A {\n    fun f(l: String) = object {\n        val pipe = \"|\"\n        fun c() = l.split(pipe)\n    }\n}",
            "object A {\n    fun f(l: String): List<String> {\n        val SEPARATOR = \"|\"\n" +
                "        return l.split(SEPARATOR)\n    }\n}",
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
            // The twenty-first review: a trailing lambda ends a name, a separator shadowed or declared twice, a typed
            // collection or a getter, `this.`, a trim by a predicate.
            "object A {\n    const val PIPE = \"|\"\n    fun f(l: String) = l.split(PIPE.ifEmpty { \",\" })\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n    fun f(l: String) = l.split(SEPARATOR.let { it })\n}",
            "object A {\n    const val PIPE = \"|\"\n    fun f(l: String) = l.split(PIPE.also { println(it) })\n}",
            "object A {\n    const val PIPE = \"|\"\n    fun f(l: String, b: Boolean) = l.substringBefore(PIPE.takeIf { b } ?: \",\")\n}",
            "import app.ext.Rows\nfun f(l: String) = l.split(Rows.PIPE.let { it })",
            "object A {\n    const val STAR = '*'\n    fun f(l: String) = l.trim(STAR.let { it })\n}",
            "object A {\n    const val PIPE = \"|\"\n    fun f(l: String) = PIPE.let { it } in l\n}",
            "fun f(l: String) = l.split(\"|\".let { it })",
            "fun f(l: String) = l.split(\"|\".also { println(it) })",
            "fun f(l: String) = l.split('|'.code.toChar())",
            "class A {\n    fun f(l: String): List<String> {\n        val SEPARATOR = \"|\"\n        return l.split(SEPARATOR)\n    }\n    companion object {\n        const val SEPARATOR = \"|\"\n    }\n}",
            "object Md {\n    val SEPARATOR = \"|\"\n    fun f(l: String) = l.split(SEPARATOR)\n}\nobject Ids {\n    const val SEPARATOR = \"|\"\n}",
            "import app.ext.Md\nfun f(l: String) = l.split(Md.SEPARATOR)",
            "import app.ext.Outer\nfun f(l: String) = l.split(Outer.Inner.SEPARATOR.toString())",
            "object A {\n    val SEPARATORS: List<String> = listOf(\"|\")\n    fun f(l: String) = l.split(*SEPARATORS.toTypedArray())\n}",
            "val SEPARATORS: List<String> = listOf(\"|\")\nfun f(l: String) = l.split(*SEPARATORS.toTypedArray())",
            "object A {\n    private val SEPARATORS: Set<String> = setOf(\"|\")\n    fun f(l: String) = l.split(SEPARATORS.first())\n}",
            "interface I {\n    val SEPARATOR: String get() = \"|\"\n    fun f(l: String) = l.split(SEPARATOR)\n}",
            "object A {\n    val SEPARATOR = \"|\"\n    fun f(l: String) = l.split(this.SEPARATOR)\n}",
            "fun f(l: String) = l.trimStart { it == '*' }",
            "object A {\n    val SEPARATOR: String\n        = \"|\"\n    fun f(l: String) = l.split(SEPARATOR)\n}",
            "fun f(l: String) = l.trim { it == '[' || it == ']' }"
        )

        // A trusted separator's name alone: `const` or at the file's top, outside core, named so, set to a literal;
        // and what reads no mark.
        val SEPARATORS = listOf(
            "import app.ext.Rows.SEPARATOR as S\nfun f(l: String) = l.split(S)",
            "import app.ext.Rows\nfun f(l: String) = l.split(Rows.SEPARATOR)",
            "import app.ext.TOP_SEPARATOR\nfun f(l: String) = l.split(TOP_SEPARATOR)",
            "object A {\n    object B {\n        const val SEPARATOR = \"|\"\n" +
                "        fun f(l: String) = l.split(SEPARATOR)\n    }\n}",
            "enum class E {\n    X;\n    fun f(l: String) = l.split(SEPARATOR)\n    companion object {\n" +
                "        private const val SEPARATOR = \"|\"\n    }\n}",
            "class C {\n    fun g() = 1\n    fun f(l: String) = l.split(SEPARATOR)\n    private companion object {\n" +
                "        private const val SEPARATOR = \"|\"\n    }\n}",
            "class A {\n    fun kind() = A::class\n    fun f(l: String) = l.split(SEPARATOR)\n    companion object {\n" +
                "        const val SEPARATOR = \"|\"\n    }\n}",
            "object A {\n    const val FIELD_SEPARATORS = \"|\"\n    fun f(l: String) = l.split(FIELD_SEPARATORS)\n}",
            "const val SEPARATOR = \"|\"\nfun f(l: String) = l.split(SEPARATOR)",
            "val SEPARATOR = \"|\"\nfun f(l: String) = l.split(SEPARATOR)",
            "private const val SEPARATOR = \"|\"\n" +
                "fun f(l: String) = l.substringAfter(delimiter = SEPARATOR, missingDelimiterValue = \"\")",
            "object A {\n    const val SEPARATOR = '|'\n    fun f(l: String) = l.split(SEPARATOR)\n}",
            "object A {\n    const val SEPARATOR = \"\"\"|\"\"\"\n    fun f(l: String) = l.split(SEPARATOR)\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n    fun f(l: String) = SEPARATOR in l\n}",
            // The twenty-first review: `const` after another modifier, each declaration's own trust, another
            // value's member, and an `in` that opens a `when` branch, which has no left operand.
            "object A {\n    const private val SEPARATOR = \"|\"\n    fun f(l: String) = l.split(SEPARATOR)\n}",
            "object A {\n    const val SEPARATOR = \"|\"\n    fun f(l: String) = l.split(this.SEPARATOR)\n}",
            "import app.ext.Ids\nfun f(l: String) = l.split(Ids.SEPARATOR)",
            "import app.ext.Outer\nfun f(l: String) = l.split(Outer.Inner.SEPARATOR)",
            "import app.ext.Outer\nfun f(l: String) = l.split(Outer.Nested.SEPARATOR)",
            "object A {\n    const val PIPE = \"|\"\n    fun f(l: String, o: Holder) = l.split(o.PIPE)\n}",
            "object A {\n    const val PIPE = \"|\"\n    fun f(l: String, o: Holder) = l.split(o.PIPE.ifBlank { \",\" })\n}",
            "fun f(c: Char) = when (c) {\n    'x' -> \"|\"\n    !in \"abc\" -> \"a\"\n    else -> \"b\"\n}",
            "fun f(c: Char) = when (c) {\n    'x' -> \"|\"\n    in \"abc\" -> \"a\"\n    else -> \"b\"\n}",
            "fun f(c: Char) = when (c) {\n    'x' -> { \"|\" }\n    !in \"abc\" -> \"a\"\n    else -> \"b\"\n}",
            "fun f(s: String) = when (s) {\n    \"x\" -> \"|\"\n    !in listOf(\"a\", \"b\") -> \"a\"\n    else -> \"b\"\n}"
        )
    }
}
