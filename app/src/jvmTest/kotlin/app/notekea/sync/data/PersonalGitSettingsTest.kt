package app.notekea.sync.data

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git
import org.eclipse.jgit.attributes.FilterCommand
import org.eclipse.jgit.attributes.FilterCommandRegistry
import org.eclipse.jgit.lib.Config
import org.eclipse.jgit.lib.Constants
import org.eclipse.jgit.lib.RepositoryState
import org.eclipse.jgit.storage.file.FileBasedConfig
import org.eclipse.jgit.storage.file.UserConfigFile
import org.eclipse.jgit.treewalk.TreeWalk
import org.eclipse.jgit.util.FS
import org.eclipse.jgit.util.SystemReader
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Git settings of a person who uses Git for more than their notes: none of them keeps a vault from syncing. */
class PersonalGitSettingsTest : TwoComputers("notekea-settings") {
    private val computer = SystemReader.getInstance()
    private val settings = File(root, "gitconfig")
    private val otherSettings = File(root, "config/git/config")
    private val system = File(root, "system-gitconfig")

    @BeforeTest
    fun setUp() {
        SystemReader.setInstance(
            object : SystemReader.Delegate(computer) {
                override fun openUserConfig(parent: Config?, fs: FS) =
                    UserConfigFile(parent, settings, otherSettings, fs)

                override fun openSystemConfig(parent: Config?, fs: FS?) = FileBasedConfig(parent, system, fs)
            }
        )
    }

    @AfterTest
    fun giveBack() = SystemReader.setInstance(computer)

    @Test
    fun `a first sync, a rebase and a merge end well, whatever the settings ask of merges and commits`() {
        val hooks = File(root, "hooks").apply { mkdirs() }

        listOf("pre-commit", "commit-msg").forEach {
            val hook = File(hooks, it)
            hook.writeText("#!/bin/sh\necho ran >> \"${root.invariantSeparatorsPath}/hooked\"\nexit 1\n")
            hook.setExecutable(true)
        }

        settings.writeText(
            """
            [commit]
                gpgSign = true
            [merge]
                conflictStyle = zdiff3
                ff = only
            [diff]
                algorithm = patience
            [core]
                hooksPath = ${hooks.invariantSeparatorsPath}
            """.trimIndent()
        )

        system.writeText("[core]\n\tautocrlf = true\n")

        val synced = runBlocking { aRebaseAndAMerge() }

        assertEquals(
            List(synced.size) { Outcome.Success(Unit) } to
                listOf("laptop\n", "desktop, again\n", "laptop\n", null),
            synced to
                listOf("Plan.md", "Ideas.md", "Ideas (conflict).md").map { desktop.read(it) } + root.read("hooked")
        )
    }

    @Test
    fun `the person's name signs their notes, and the files they never share are left out`() {
        val ignored = File(root, "ignored").apply { writeText("*.draft\n") }
        settings.writeText("[core]\n\texcludesFile = ${ignored.invariantSeparatorsPath}\n")
        system.writeText("[user]\n\tname = Ana\n\temail = ana@example.com\n")
        laptop.write("Plan.md", "first\n")
        laptop.write("Plan.draft", "not yet\n")

        runBlocking { listOf(laptop, desktop).forEach { git.connect(it.path, url, null) } }

        val author = Git.open(laptop).use {
            it
                .log()
                .call()
                .first()
                .authorIdent
        }

        assertEquals(
            listOf("Ana", "ana@example.com", "first\n", null),
            listOf(author.name, author.emailAddress, desktop.read("Plan.md"), desktop.read("Plan.draft"))
        )
    }

    @Test
    fun `the settings kept in the folder of settings count, alone and beside the ones at home`() {
        val ignored = File(root, "ignored").apply { writeText("*.draft\n") }

        root.write(
            "config/git/config",
            """
            [core]
                excludesFile = ${ignored.invariantSeparatorsPath}
            [user]
                name = Ana
                email = ana@example.com
            [url "$url"]
                insteadOf = notes:
            """.trimIndent()
        )

        laptop.write("Plan.md", "first\n")
        laptop.write("Plan.draft", "not yet\n")
        val alone = runBlocking { git.connect(laptop.path, "notes:", null) }

        settings.writeText("[user]\n\tname = Ana at work\n")
        desktop.write("Ideas.draft", "not yet\n")
        val beside = runBlocking { git.connect(desktop.path, "notes:", null) }
        laptop.write("Plan.md", "second\n")
        runBlocking { synced(laptop) }

        assertEquals(
            listOf(Outcome.Success(Unit), Outcome.Success(Unit)),
            listOf(alone, beside)
        )

        assertEquals(
            listOf("Ana at work <ana@example.com>: Plan.md", "Ana <ana@example.com>: Plan.md"),
            sharedBy()
        )
    }

    // As Git LFS works: a filter of the person's settings, and a hook that uploads what it took out.
    @Test
    fun `a file is shared through the filter the settings give it, and what waits for the push runs`() {
        val attributes = File(root, "attributes").apply { writeText("*.png filter=swapped\n") }
        val hooks = File(root, "hooks").apply { mkdirs() }
        val hook = File(hooks, "pre-push")
        hook.writeText("#!/bin/sh\necho ran >> \"${root.invariantSeparatorsPath}/uploaded\"\n")
        hook.setExecutable(true)

        settings.writeText(
            """
            [core]
                attributesFile = ${attributes.invariantSeparatorsPath}
                hooksPath = ${hooks.invariantSeparatorsPath}
            [filter "swapped"]
                useJGitBuiltin = true
                required = true
            """.trimIndent()
        )

        laptop.write("Map.png", "Picture")

        SWAPS.forEach { FilterCommandRegistry.register(it) { _, input, output -> SwappedCase(input, output) } }
        runBlocking { listOf(laptop, desktop).forEach { git.connect(it.path, url, null) } }
        SWAPS.forEach { FilterCommandRegistry.unregister(it) }

        assertEquals(
            listOf("pICTURE", "Picture", "ran\n"),
            listOf(sharedTextOf("Map.png"), desktop.read("Map.png"), root.read("uploaded"))
        )
    }

    // Their own `git pull` there reads the computer's settings whole: only the vault's keep its line ends.
    @Test
    fun `the vault's own repository says its line ends are kept, and nothing of signing unless it asked for it`() {
        system.writeText("[core]\n\tautocrlf = true\n")
        laptop.write("Plan.md", "first\n")
        runBlocking { git.connect(laptop.path, url, null) }
        val connected = keptBy(laptop)

        Git.open(laptop).use {
            it.repository.config.setString("commit", null, "gpgsign", "true")
            it.repository.config.save()
        }

        runBlocking { synced(laptop) }

        assertEquals(
            listOf(listOf("false", null), listOf("false", "false")),
            listOf(connected, keptBy(laptop))
        )
    }

    // The vault's own repository can ask it too, and JGit throws in the middle of the rebase.
    @Test
    fun `a rebase that fails leaves the vault as it was, not half way`() = runBlocking {
        laptop.write("Plan.md", "first\n")
        listOf(laptop, desktop).forEach { git.connect(it.path, url, null) }

        Git.open(desktop).use {
            it.repository.config.setString("merge", null, "conflictStyle", "zdiff3")
            it.repository.config.save()
        }

        laptop.write("Plan.md", "laptop\n")
        synced(laptop)
        desktop.write("Plan.md", "desktop\n")
        val pulled = git.pull(desktop.path, null)

        assertEquals(
            listOf<Any?>(true, RepositoryState.SAFE, "desktop\n"),
            listOf(pulled is Outcome.Failure, desktop.state(), desktop.read("Plan.md"))
        )
    }

    private suspend fun aRebaseAndAMerge(): List<Outcome<Unit, *>> {
        laptop.write("Plan.md", "first\n")
        val connected = listOf(laptop, desktop).map { git.connect(it.path, url, null) }

        laptop.write("Plan.md", "laptop\n")
        desktop.write("Ideas.md", "desktop\n")
        val rebased = listOf(laptop, desktop).flatMap { synced(it) }

        laptop.write("Ideas.md", "laptop\n")
        desktop.write("Ideas.md", "desktop, again\n")
        return connected + rebased + listOf(laptop, desktop).flatMap { synced(it) }
    }

    // Each commit of the remote, the last one first: who made it and the files it holds.
    private fun sharedBy(): List<String> = Git.open(remote).use { git ->
        git.log().all().call().map { commit ->
            val files = TreeWalk(git.repository).use { walk ->
                walk.addTree(commit.tree)
                generateSequence { walk.takeIf { it.next() }?.pathString }.toList()
            }

            "${commit.authorIdent.name} <${commit.authorIdent.emailAddress}>: ${files.joinToString()}"
        }
    }

    // The line ends and the signature the vault's own file asks for, whatever the computer's settings say.
    private fun keptBy(vault: File): List<String?> {
        val own = Config().apply { fromText(File(vault, ".git/config").readText()) }
        return listOf(own.getString("core", null, "autocrlf"), own.getString("commit", null, "gpgsign"))
    }

    private fun sharedTextOf(path: String): String = Git.open(remote).use { git ->
        val last = git
            .log()
            .all()
            .call()
            .first()

        TreeWalk.forPath(git.repository, path, last.tree).use {
            git.repository
                .open(it.getObjectId(0))
                .bytes
                .decodeToString()
        }
    }

    // Undoes itself: what cleans a file for the remote gives it back on the other computer.
    private class SwappedCase(input: InputStream, output: OutputStream) : FilterCommand(input, output) {
        override fun run(): Int {
            val text = `in`.use { it.readBytes() }.decodeToString()

            out.use {
                it.write(
                    text
                        .map { char -> if (char.isUpperCase()) char.lowercaseChar() else char.uppercaseChar() }
                        .joinToString("")
                        .encodeToByteArray()
                )
            }

            return -1
        }
    }

    private suspend fun synced(vault: File) = listOf(
        git.commitAll(vault.path, "work"),
        git.pull(vault.path, null),
        git.push(vault.path, null)
    )

    private companion object {
        val SWAPS = listOf("clean", "smudge").map { "${Constants.BUILTIN_FILTER_PREFIX}swapped/$it" }
    }
}
