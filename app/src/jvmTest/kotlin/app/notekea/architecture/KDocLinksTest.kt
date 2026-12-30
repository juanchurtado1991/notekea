package app.notekea.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class KDocLinksTest : ArchitectureTestBase() {
    private val sources = allCodeScope.files.map {
        Source(
            it.path,
            it.packagee?.name.orEmpty(),
            it.text
        )
    }

    private val declaredByPackage = sources
        .groupBy { it.packageName }
        .mapValues { (_, files) ->
            files.flatMapTo(mutableSetOf()) { file ->
                DECLARATION.findAll(input = file.code).map {
                    it.groupValues[1]
                }
            }
        }

    @Test
    fun `a KDoc link names something its file can see`() {
        val broken = sources.flatMap { source ->
            val visible = declaredByPackage.getValue(key = source.packageName) + KOTLIN_NAMES

            source
                .links()
                .filterNot { link ->
                    val name = link.substringBefore('.')

                    val isInCode = Regex(pattern = "\\b$name\\b").containsMatchIn(source.code)

                    name in visible || isInCode
                }.map { "${source.path}: [$it]" }
        }

        assertEquals(
            emptyList(),
            broken,
            "GUIDELINES.md §6: a KDoc links only what the file declares, imports or shares a package with"
        )
    }

    @Test
    fun `a class named in the rules exists`() {
        // Konsist leaves buildSrc out, whose classes the rules name too.
        val buildSources = File(ROOT, "$BUILD_SRC_MODULE_NAME/src")
            .walkTopDown()
            .filter { it.extension == "kt" }
            .map { Source(it.path, packageName = "", it.readText()) }

        val known = (sources + buildSources).flatMapTo(mutableSetOf()) { source ->
            WORD.findAll(source.code).map { it.value } + File(source.path).nameWithoutExtension
        }

        val missing = RULES.flatMap { document ->
            CLASS_NAME
                .findAll(File(ROOT, document).readText())
                .map { it.groupValues[1] }
                .filterNot { it in known }
                .map { "$document: `$it`" }
        }

        assertEquals(emptyList(), missing, "The documents of the code name only classes that are in it")
    }

    @Test
    fun `a project file named in a KDoc exists`() {
        val root = File(ROOT).canonicalFile

        val existing = root
            .walkTopDown()
            .onEnter {
                it.name !in SKIPPED_FOLDERS
            }.filter { it.isFile }
            .map {
                "/" + it.relativeTo(root).invariantSeparatorsPath
            }.toList()

        val missing = sources.flatMap { source ->
            source
                .namedFiles()
                .filterNot { name ->
                    existing.any { it.endsWith("/$name") }
                }.map { "${source.path}: `$it`" }
        }

        assertEquals(
            emptyList(),
            missing,
            "GUIDELINES.md §6: a KDoc names only files that are in the repository"
        )
    }

    private class Source(
        val path: String,
        val packageName: String,
        val text: String
    ) {
        val code = text.replace(COMMENT, "")
        private val docs = KDOC
            .findAll(input = text)
            .map { it.value }
            .toList()

        fun links(): List<String> = docs.flatMap { doc ->
            LINK
                .findAll(input = doc.replace(CODE_SPAN, ""))
                .map {
                    it.groupValues[1]
                }
        }

        fun namedFiles(): List<String> = docs.flatMap { doc ->
            PROJECT_FILE.findAll(input = doc).map {
                it.groupValues[1]
            }
        }
    }

    private companion object {
        const val ROOT = ".."
        val CLASS_NAME = Regex("`([A-Z]\\w*[a-z][A-Z]\\w*)`")
        val CODE_SPAN = Regex("`[^`\\n]*`")
        val COMMENT = Regex("/\\*.*?\\*/|//[^\\n]*", RegexOption.DOT_MATCHES_ALL)
        val DECLARATION = Regex(
            "\\b(?:class|interface|object|fun|val|var|typealias)\\s+(?:<[^>]+>\\s*)?(?:[\\w.<>?, " +
                "]+\\.)?(\\w+)"
        )
        val KDOC = Regex("/\\*\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL)
        val KOTLIN_NAMES = setOf("String", "Int", "Long", "Boolean", "List", "Set", "Map", "Unit", "Pair", "Throwable")
        val LINK = Regex("(?<!\\])\\[([A-Za-z_][\\w.]*)\\](?![(\\[])")
        val PROJECT_FILE = Regex("`((?:[\\w.-]+/)*(?:[\\w.-]+\\.(?:kt|kts|sh)|[A-Z][A-Z0-9_]*\\.md)|docs/[\\w./-]+)`")
        val RULES = listOf("docs/ARCHITECTURE.md", "docs/GUIDELINES.md")
        val SKIPPED_FOLDERS = setOf(".git", ".gradle", ".idea", ".kotlin", "build", "node_modules")
        val WORD = Regex("\\w+")
    }
}
