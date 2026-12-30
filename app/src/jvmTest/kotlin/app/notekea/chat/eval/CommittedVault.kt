package app.notekea.chat.eval

import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.domain.ChatTurn
import app.notekea.feature.chat.domain.FakeChatHistoryStore
import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.presentation.model.ChatIntent
import java.io.File
import java.nio.file.Files

/** The committed Sample Vault copied out of Git for a probe, so the user's local edits to it change nothing. */
internal object CommittedVault {
    private const val VAULT = "Sample Vault"

    /** The committed vault's files, by their path in it, with their bytes: what a probe's copy started as. */
    fun committed(): Map<String, ByteArray> {
        val root = "smoke-data/vaults/$VAULT/"

        return git("ls-files", "-z", "--", root)
            .decodeToString()
            .split('\u0000')
            .filter { it.isNotEmpty() }
            .associate {
                it.removePrefix(prefix = root) to git("show", "HEAD:$it")
            }
    }

    fun copy(): File {
        val vault = Files
            .createTempDirectory("notekea-probe")
            .resolve(VAULT)
            .toFile()

        val root = "smoke-data/vaults/$VAULT/"

        git("ls-files", "-z", "--", root)
            .decodeToString()
            .split('\u0000')
            .filter { it.isNotEmpty() }
            .forEach { file ->
                val target = File(vault, file.removePrefix(root))
                target.parentFile.mkdirs()
                target.writeBytes(git("show", "HEAD:$file"))

                // When the note was last committed, so "the last note I wrote" is the vault's, not the copy's.
                git("log", "-1", "--format=%ct", "--", file)
                    .decodeToString()
                    .trim()
                    .toLongOrNull()
                    ?.let { target.setLastModified(it * MILLIS_PER_SECOND) }
            }

        return vault
    }

    /** What the app's tree tells the chat of [vault]: its [notes], and its charts beside them. */
    fun notesChange(
        notes: Collection<NoteEntry>,
        vault: File
    ): ChatIntent = ChatIntent.OnNotesChange(
        notes,
        vault
            .walkTopDown()
            .filter {
                it.isFile && it.name.endsWith(ChartFile.EXTENSION)
            }.map { RelativePath(it.relativeTo(vault).invariantSeparatorsPath) }
            .toList()
    )

    /** `-PchatVault=<folder>` probes a copy of that vault instead of the Sample Vault (a PDF pasted in a note). */

    fun own(): File? = System
        .getProperty(VAULT_PROPERTY)
        ?.takeIf { it.isNotBlank() }
        ?.let { folder ->
            val copy = Files
                .createTempDirectory("notekea-probe")
                .resolve(File(folder).name)
                .toFile()

            File(folder).copyRecursively(copy)
            copy
        }

    /** The notes of [vault] written since [started], to read what a card's Do it put in it. */
    fun writtenSince(vault: File, started: Long): String = vault
        .walkTopDown()
        .filter {
            it.isFile &&
                it.extension == "md" &&
                it.lastModified() > started
        }.joinToString("") { "\n<!-- wrote ${it.name}:\n${it.readText()}\n-->" }

    private fun git(vararg arguments: String): ByteArray {
        val process = ProcessBuilder(listOf("git") + arguments).directory(File("..").canonicalFile).start()

        val output = process.inputStream.readBytes()
        check(process.waitFor() == 0) { "git ${arguments.first()} failed" }

        return output
    }

    /** A chat of [earlier] turns from an earlier session, as the app finds one when [vault] opens again. */
    fun earlierChat(
        vault: File,
        earlier: Int
    ): FakeChatHistoryStore = FakeChatHistoryStore().apply {
        turns[vault.path] = (1..earlier).map {
            ChatTurn(
                "How much water do the arepas need, take $it?",
                ChatScope.VAULT,
                TurnOutcome.ANSWERED,
                EARLIER_ANSWER.repeat(EARLIER_REPEATS),
                emptyList(),
                null
            )
        }
    }

    private const val EARLIER_ANSWER = "You wrote that the arepas need 2½ cups of warm water and rest five minutes. "
    private const val EARLIER_REPEATS = 6
    private const val VAULT_PROPERTY = "notekea.chat.vault"
    private const val MILLIS_PER_SECOND = 1_000L
}
