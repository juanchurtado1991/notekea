package app.notekea.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

/** A constant is read wherever it is set: by its object, an import, an alias, a companion or its package. */
class FileConstantsTest {
    // The eighth review of 2026-12-20: a companion's import, a getter, a top-level constant and an import's alias
    // were read as unknown, so a Markdown token set in one file was read by in another unseen.
    @Test
    fun `a constant of another file is known by every name a file reads it by`() {
        val missed = USES.filter { code ->
            GrammarCopies(
                source = "package app.notekea.z\n$code",
                core = CONSTANTS
            ).copies().isEmpty()
        }

        assertEquals(expected = emptyList(), actual = missed)
    }

    @Test
    fun `a name no import or package makes another file's is not its constant`() {
        val flagged = listOf(
            "import app.notekea.b.Other\nfun f(l: String) = l.startsWith(Other.R)",
            "fun f(l: String, TOP: String) = l.startsWith(TOP)"
        ).filter { code ->
            GrammarCopies(
                source = "package app.notekea.z\n$code",
                core = CONSTANTS
            ).copies().isNotEmpty()
        }

        assertEquals(expected = emptyList(), actual = flagged)
    }

    private companion object {
        val CONSTANTS = FileConstants.of(
            sources = listOf(
                "package app.notekea.a\nclass Foo {\n    companion object {\n        const val MARK = \"## \"\n" +
                    "    }\n}",
                "package app.notekea.b\nobject Bar {\n    private const val Q = \"> \"\n" +
                    "    const val R = Q + \"x\"\n    val T get() = \"#\"\n}",
                "package app.notekea.c\ninternal const val TOP = \"# \""
            )
        )

        val USES = listOf(
            "import app.notekea.a.Foo\nfun f(l: String) = l.startsWith(Foo.MARK)",
            "import app.notekea.a.Foo.Companion.MARK\nfun f(l: String) = l.startsWith(MARK)",
            "import app.notekea.a.Foo\nfun f(l: String) = l.startsWith(Foo.Companion.MARK)",
            "import app.notekea.b.Bar\nfun f(l: String) = l.startsWith(Bar.T)",
            "import app.notekea.c.TOP\nfun f(l: String) = l.startsWith(TOP)",
            "import app.notekea.b.Bar as B\nfun f(l: String) = l.startsWith(B.R)",
            "import app.notekea.b.Bar.R as RR\nfun f(l: String) = l.startsWith(RR)",
            "fun f(l: String) = l.startsWith(app.notekea.b.Bar.R)"
        )
    }
}
