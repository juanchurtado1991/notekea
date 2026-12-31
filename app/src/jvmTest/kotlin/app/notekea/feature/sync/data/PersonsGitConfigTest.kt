package app.notekea.feature.sync.data

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking
import org.eclipse.jgit.api.Git

/** The repository may be the person's own: their settings stay, and the notes go only where Notekea says. */
class PersonsGitConfigTest : TwoComputers("notekea-config") {
    private val old = File(root, "old.git")

    private fun notesOf(repository: File): Set<String> = Git.open(repository).use {
        GitTree.filesOf(it.repository, it.repository.resolve("refs/heads/main")).keys
    }

    @Test
    fun `connecting sends the notes to the address given and leaves the person's settings`() {
        listOf(old to true, laptop to false).forEach { (folder, isBare) ->
            Git
                .init()
                .setBare(isBare)
                .setDirectory(folder)
                .setInitialBranch("main")
                .call()
                .close()
        }
        laptop.write("Plan.md", "# Plan")
        File(laptop, ".git/config").appendText(
            """
            [commit]
                gpgsign = true
            [remote "origin"]
                url = https://old.example/notes.git
                pushurl = ${old.toURI()}
                fetch = +refs/heads/main:refs/remotes/origin/main
                fetch = +refs/notes/*:refs/notes/*

            """.trimIndent()
        )

        val connected = runBlocking { git.connect(laptop.path, url, null) }.errorOrNull()
        laptop.write("Later.md", "# Later")
        val synced = runBlocking { SyncCycle.run(git, laptop.path, null) }
        val pending = runBlocking { git.pendingChanges(laptop.path).valueOrNull() }

        val config = Git.open(laptop).use { it.repository.config }
        assertEquals(
            listOf<Any?>(
                listOf(null, null, 0),
                setOf("Plan.md", "Later.md"),
                emptySet<String>(),
                "true",
                listOf("+refs/heads/main:refs/remotes/origin/main", "+refs/notes/*:refs/notes/*")
            ),
            listOf(
                listOf(connected, synced, pending),
                notesOf(remote),
                notesOf(old),
                config.getString("commit", null, "gpgsign"),
                config.getStringList("remote", "origin", "fetch").toList()
            )
        )
    }
}
