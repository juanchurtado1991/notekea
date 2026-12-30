package app.notekea.core.notes.data

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.writeText
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class HiddenSkippingFileTreeVisitorTest {
    private val root: Path = Files.createTempDirectory("notekea-visitor")

    private val vault: Path = root.resolve(".notes")

    @AfterTest
    fun tearDown() {
        root.toFile().deleteRecursively()
    }

    private fun walk(visitor: HiddenSkippingFileTreeVisitor, start: Path): List<String> {
        val seen = mutableListOf<String>()

        visitor.recursiveVisitFiles(
            start,
            { seen += vault.relativize(it).invariantSeparatorsPathString },
            { seen += vault.relativize(it).invariantSeparatorsPathString }
        )

        return seen.sorted()
    }

    @Test
    fun `a vault named with a dot is walked, and the hidden folders below it are not`() {
        vault.resolve(".git/objects").createDirectories()

        vault.resolve("Ideas").createDirectories()

        vault
            .resolve("Ideas/Plan.md")
            .writeText("# Plan\n")

        val visitor = HiddenSkippingFileTreeVisitor()

        val walked = walk(visitor, vault)

        val hidden = vault.resolve(".trash").createDirectories()
        val insideHidden = vault.resolve(".git/refs").createDirectories()
        val plain = vault.resolve("Projects").createDirectories()

        val later = listOf(hidden, insideHidden, plain).map { walk(visitor, it) }

        assertEquals(
            listOf(
                listOf("", "Ideas", "Ideas/Plan.md"),
                emptyList(),
                emptyList(),
                listOf("Projects")
            ),
            listOf(walked) + later
        )
    }
}
