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
            "fun f(l: String, TOP: String) = l.startsWith(TOP)",
            // The twentieth review: a value of an anonymous object's or of an `init` block is no class's constant.
            "import app.notekea.d.Anon\nfun f(l: String) = l.startsWith(Anon.MARK)",
            "import app.notekea.d.Init\nfun f(l: String) = l.startsWith(Init.MARK)",
            // The twenty-first review: a function's local is no constant named by the function.
            "import app.notekea.d.local\nfun f(l: String) = l.startsWith(local.MARK)",
            // The twenty-second review: a file's name holds its last declaration, so `Twice.First.MARK` shares
            // `Twice.Second.MARK`'s key and is not read (a limit the review's document lists).
            "import app.notekea.d.Twice\nfun f(l: String) = l.startsWith(Twice.First.MARK)"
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
                "package app.notekea.c\ninternal const val TOP = \"# \"",
                "package app.notekea.d\nclass Kinds {\n    fun kind() = Kinds::class\n    companion object {\n" +
                    "        const val MARK = \"# \"\n    }\n}",
                "package app.notekea.d\nclass Typed : Base(Typed::class) {\n    companion object {\n" +
                    "        const val MARK = \"# \"\n    }\n}",
                "package app.notekea.d\nclass After {\n    fun x() = 1\n    companion object {\n" +
                    "        const val MARK = \"# \"\n    }\n}",
                "package app.notekea.d\nclass Anon {\n    fun f() = object {\n        val MARK = \"# \"\n    }\n}",
                "package app.notekea.d\nclass Bodiless\nclass Holder {\n    companion object {\n" +
                    "        const val MARK = \"# \"\n    }\n}",
                "package app.notekea.d\nclass Twice {\n    object First {\n        const val MARK = \"# \"\n" +
                    "    }\n    object Second {\n        const val MARK = \"## \"\n    }\n}",
                "package app.notekea.d\nfun local() {\n    val MARK = \"# \"\n}",
                "package app.notekea.d\nclass Init {\n    init {\n        val MARK = \"# \"\n    }\n}"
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
            "fun f(l: String) = l.startsWith(app.notekea.b.Bar.R)",
            // The nineteenth and twentieth reviews: a companion after an expression body, or after `Kinds::class`;
            // a class whose header names `Typed::class`.
            "import app.notekea.d.After\nfun f(l: String) = l.startsWith(After.MARK)",
            "import app.notekea.d.Kinds\nfun f(l: String) = l.startsWith(Kinds.MARK)",
            "import app.notekea.d.Typed\nfun f(l: String) = l.startsWith(Typed.MARK)",
            "import app.notekea.d.Twice\nfun f(l: String) = l.startsWith(Twice.Second.MARK)",
            // The twenty-second review: the nearest type word owns a block, not a bodiless class before it.
            "import app.notekea.d.Holder\nfun f(l: String) = l.startsWith(Holder.MARK)"
        )
    }
}
