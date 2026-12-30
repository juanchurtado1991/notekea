package app.notekea.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

class FileConstantsTest {
    @Test
    fun `a constant of another file is known by every name a file reads it by`() {
        val missed = USES.filter { code ->
            GrammarCopies("package app.notekea.z\n$code", CONSTANTS).copies().isEmpty()
        }

        assertEquals(emptyList(), missed)
    }

    @Test
    fun `a name no import or package makes another file's is not its constant`() {
        val flagged = listOf(
            "import app.notekea.b.Other\nfun f(l: String) = l.startsWith(Other.R)",
            "fun f(l: String, TOP: String) = l.startsWith(TOP)",
            "import app.notekea.d.Anon\nfun f(l: String) = l.startsWith(Anon.MARK)",
            "import app.notekea.d.Init\nfun f(l: String) = l.startsWith(Init.MARK)",
            "import app.notekea.d.local\nfun f(l: String) = l.startsWith(local.MARK)",
            // A file's name holds its last declaration, so `Twice.First.MARK` is not read: a known limit.
            "import app.notekea.d.Twice\nfun f(l: String) = l.startsWith(Twice.First.MARK)"
        ).filter { code ->
            GrammarCopies("package app.notekea.z\n$code", CONSTANTS).copies().isNotEmpty()
        }

        assertEquals(emptyList(), flagged)
    }

    private companion object {
        val CONSTANTS = FileConstants.of(
            listOf(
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
            "import app.notekea.d.After\nfun f(l: String) = l.startsWith(After.MARK)",
            "import app.notekea.d.Kinds\nfun f(l: String) = l.startsWith(Kinds.MARK)",
            "import app.notekea.d.Typed\nfun f(l: String) = l.startsWith(Typed.MARK)",
            "import app.notekea.d.Twice\nfun f(l: String) = l.startsWith(Twice.Second.MARK)",
            "import app.notekea.d.Holder\nfun f(l: String) = l.startsWith(Holder.MARK)"
        )
    }
}
