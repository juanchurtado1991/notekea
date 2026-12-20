package app.notekea.chat.data

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.domain.conversation.ProposalOutcome
import app.notekea.chat.domain.conversation.ProposedChange
import app.notekea.chat.domain.conversation.TurnItem
import app.notekea.chat.domain.tools.ToolOrigin
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.notes.domain.RelativePath
import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.platformLogWriter
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toOkioPath
import java.nio.file.Files
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chat history on the disk: one file per vault, read back as written, and an empty chat for a damaged file. */
class FileChatHistoryStoreTest {
    private val folder = Files.createTempDirectory("notekea-chat")
    private val store = storeOn(fileSystem = FileSystem.SYSTEM)

    private val turn = ChatTurn(
        question = "¿Cuánta agua lleva la masa?",
        scope = ChatScope.FOLDER,
        outcome = TurnOutcome.ANSWERED,
        answer = "Dos tazas y media [1].",
        sources = listOf(
            AnswerSource(
                number = 1,
                note = RelativePath(value = "Recipes/Arepas.md"),
                headingPath = listOf("Arepas", "Ingredients"),
                range = 10..42,
                text = "2½ cups of warm water"
            )
        ),
        scopeName = "Recipes"
    )

    @Test
    fun `each vault keeps its own turns, read back as written, and clearing one leaves the other`() =
        runBlocking {
            val unanswered = turn.copy(outcome = TurnOutcome.NOT_FOUND)

            store.save(vaultPath = VAULT, conversation = Conversation(turns = listOf(turn)))

            store.save(vaultPath = OTHER, conversation = Conversation(turns = listOf(unanswered)))

            val saved = store.load(vaultPath = VAULT).turns to store
                .load(vaultPath = OTHER)
                .turns
                .map { it.outcome }

            store.clear(vaultPath = VAULT)
            val files = folder.listDirectoryEntries().size

            assertEquals(
                expected = Triple(listOf(turn) to listOf(TurnOutcome.NOT_FOUND), Conversation(), 1),
                actual = Triple(saved, store.load(vaultPath = VAULT), files)
            )
        }

    @Test
    fun `a damaged file is an empty chat, and the next save replaces it`() = runBlocking {
        store.save(vaultPath = VAULT, conversation = Conversation(turns = listOf(turn)))

        folder.listDirectoryEntries().single().writeText(text = "{ not json")

        val damaged = store.load(vaultPath = VAULT)

        store.save(vaultPath = VAULT, conversation = Conversation(turns = listOf(turn)))

        assertEquals(
            expected = Conversation() to listOf(turn),
            actual = damaged to store.load(vaultPath = VAULT).turns
        )
    }

    // `docs/agent-loop.md`, step 3: a chat reopened knows what it read and did, and what was compacted.
    @Test
    fun `a turn's calls, results and proposal, and the chat's summary, are read back as written`() =
        runBlocking {
            val worked = ChatTurn(
                question = "make a table of the contract",
                scope = ChatScope.VAULT,
                outcome = TurnOutcome.ACTED,
                items = listOf(
                    TurnItem.Call(name = "read", target = "Contract/contract"),
                    TurnItem.Result(
                        text = "read \"contract\" (120 words)",
                        origin = ToolOrigin.VAULT
                    ),
                    TurnItem.Proposal(
                        changes = listOf(
                            ProposedChange(
                                kind = ActionKind.WRITE_FROM_NOTES,
                                notes = listOf(RelativePath(value = "Contract/contract.md")),
                                start = "| Pros | Cons |",
                                title = "Pros and cons"
                            )
                        ),
                        outcome = ProposalOutcome.CANCELLED,
                        problem = null
                    )
                ) + turn.items,
                scopeName = null
            )

            val conversation = Conversation(
                turns = listOf(turn, worked),
                summary = "They asked about the arepas.",
                compacted = 1
            )

            store.save(vaultPath = VAULT, conversation = conversation)

            assertEquals(
                expected = conversation,
                actual = store.load(vaultPath = VAULT)
            )
        }

    // A history written before step 3 holds, for each turn, only its answer and its sources.
    @Test
    fun `a history of the format before is read once as turns that only answered`() = runBlocking {
        store.save(vaultPath = VAULT, conversation = Conversation())

        folder.listDirectoryEntries().single().writeText(
            text = """{"version":1,"turns":[{"question":"¿Cuánta agua lleva la masa?","scope":"FOLDER",""" +
                """"scopeName":"Recipes","outcome":"ANSWERED","answer":"Dos tazas y media [1].","sources":""" +
                """[{"number":1,"note":"Recipes/Arepas.md","first":10,"last":42,"text":"2½ cups of warm """ +
                """water","headingPath":["Arepas","Ingredients"]}]}]}"""
        )

        assertEquals(
            expected = Conversation(turns = listOf(turn)),
            actual = store.load(vaultPath = VAULT)
        )
    }

    // The macOS smoke of 2026-11-12: two saves at once shared the partial file, and the second found it moved away.
    @Test
    fun `saves at the same time each land, and none fails on the other's partial file`() =
        runBlocking {
            val failures = mutableListOf<String>()

            Logger.setLogWriters(
                object : LogWriter() {
                    override fun log(
                        severity: Severity,
                        message: String,
                        tag: String,
                        throwable: Throwable?
                    ) {
                        synchronized(failures) { failures += message }
                    }
                }
            )

            try {
                (1..SAVES)
                    .map { count ->
                        async {
                            store.save(
                                vaultPath = VAULT,
                                conversation = Conversation(turns = List(size = count) { turn })
                            )
                        }
                    }
                    .awaitAll()
            } finally {
                Logger.setLogWriters(platformLogWriter())
            }

            assertEquals(expected = emptyList(), actual = failures)
        }

    // The code review of 2026-12-20: Windows refuses to replace a file while it is read, and the history was moved
    // in place once, so a save while the chat read it was lost.
    @Test
    fun `a save the system refuses for a moment lands when tried again`() = runBlocking {
        var refusals = 2

        val busy = object : ForwardingFileSystem(delegate = FileSystem.SYSTEM) {
            override fun atomicMove(source: Path, target: Path) {
                if (refusals-- > 0) throw IOException("The file is in use by another process")
                super.atomicMove(source = source, target = target)
            }
        }

        storeOn(fileSystem = busy).save(
            vaultPath = VAULT,
            conversation = Conversation(turns = listOf(turn))
        )

        assertEquals(
            expected = listOf(turn),
            actual = store.load(vaultPath = VAULT).turns
        )
    }

    private fun storeOn(fileSystem: FileSystem) = FileChatHistoryStore(
        fileSystem = fileSystem,
        folder = folder.toOkioPath(),
        dispatchers = JvmAppDispatchers()
    )

    private companion object {
        const val VAULT = "/home/someone/Notes"
        const val OTHER = "/home/someone/Work"
        const val SAVES = 40
    }
}
