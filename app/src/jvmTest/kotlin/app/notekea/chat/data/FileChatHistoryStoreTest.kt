package app.notekea.chat.data

import app.notekea.chat.domain.ChatScope
import app.notekea.chat.domain.ChatTurn
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.domain.conversation.ProposalOutcome
import app.notekea.chat.domain.conversation.ProposedChange
import app.notekea.chat.domain.conversation.TurnAsked
import app.notekea.chat.domain.conversation.TurnItem
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.turn.Chosen
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.notes.data.refusingMoves
import app.notekea.core.notes.domain.RelativePath
import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import co.touchlab.kermit.platformLogWriter
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import java.nio.file.Files
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chat history on the disk: one file per vault, read back as written, and an empty chat for a damaged file. */
class FileChatHistoryStoreTest {
    private val folder = Files.createTempDirectory("notekea-chat")
    private val store = storeOn(FileSystem.SYSTEM)

    private val turn = ChatTurn(
        "¿Cuánta agua lleva la masa?",
        ChatScope.FOLDER,
        TurnOutcome.ANSWERED,
        "Dos tazas y media [1].",
        listOf(
            AnswerSource(
                1,
                RelativePath("Recipes/Arepas.md"),
                listOf("Arepas", "Ingredients"),
                10..42,
                "2½ cups of warm water"
            )
        ),
        "Recipes"
    )

    @Test
    fun `each vault keeps its own turns, read back as written, and clearing one leaves the other`() = runBlocking {
        val unanswered = turn.copy(outcome = TurnOutcome.NOT_FOUND)

        store.save(VAULT, Conversation(listOf(turn)))

        store.save(OTHER, Conversation(listOf(unanswered)))

        val saved = store.load(vaultPath = VAULT).turns to store
            .load(vaultPath = OTHER)
            .turns
            .map { it.outcome }

        store.clear(VAULT)
        val files = folder.listDirectoryEntries().size

        assertEquals(
            Triple(listOf(turn) to listOf(TurnOutcome.NOT_FOUND), Conversation(), 1),
            Triple(saved, store.load(VAULT), files)
        )
    }

    @Test
    fun `a question back is read back with its options and the request they are for`() = runBlocking {
        val log = RelativePath("Clinic/Log.md")
        val visits = listOf("- 12/01 Berta", "- 12/09 Samuel")
        val choices = visits.associateWith { Chosen(log, FrameEntry(it, "December")) }

        val task = TurnTask("move the visit")
            .answered("Which one?", "Clinic/Log", listOf("Clinic/Log", "Vet/Log"), Chosen(log))
            .goingOn("to noon")

        val asked = turn.copy(asked = TurnAsked(task, visits, choices, "the visit"))
        store.save(VAULT, Conversation(listOf(asked, turn)))

        assertEquals(listOf(asked, turn), store.load(VAULT).turns)
    }

    @Test
    fun `a damaged file is an empty chat, and the next save replaces it`() = runBlocking {
        store.save(VAULT, Conversation(listOf(turn)))

        folder.listDirectoryEntries().single().writeText("{ not json")

        val damaged = store.load(VAULT)

        store.save(VAULT, Conversation(listOf(turn)))

        assertEquals(
            Conversation() to listOf(turn),
            damaged to store.load(VAULT).turns
        )
    }

    // The review of 2026-12-28: the first turn after a damaged file, or one of a newer version, wrote over every turn.
    @Test
    fun `a file that is not read is set aside whole, each its own, until the chat is cleared`() = runBlocking {
        val damaged = listOf("{ no se lee", "{ ni esto")

        damaged.forEach { text ->
            store.save(VAULT, Conversation(listOf(turn)))
            folder.listDirectoryEntries().single { "unread" !in it.name }.writeText(text)
            store.load(VAULT)
        }

        store.save(VAULT, Conversation(listOf(turn)))
        val aside = folder.listDirectoryEntries().filter { "unread" in it.name }.map { it.readText() }
        store.clear(VAULT)

        assertEquals(
            damaged.toSet() to 0,
            aside.toSet() to folder.listDirectoryEntries().size
        )
    }

    // `docs/agent-loop.md`, step 3: a chat reopened knows what it read and did, and what was compacted.
    @Test
    fun `a turn's calls and proposal, and the chat's summary, are read back as written`() = runBlocking {
        val worked = ChatTurn(
            "make a table of the contract",
            ChatScope.VAULT,
            TurnOutcome.ACTED,
            listOf(
                TurnItem.Call("read", "Contract/contract"),
                TurnItem.Proposal(
                    listOf(
                        ProposedChange(
                            ActionKind.WRITE_FROM_NOTES,
                            listOf(RelativePath("Contract/contract.md")),
                            "| Pros | Cons |",
                            "Pros and cons"
                        )
                    ),
                    ProposalOutcome.CANCELLED,
                    null
                )
            ) + turn.items,
            null
        )

        val conversation = Conversation(
            listOf(turn, worked),
            "They asked about the arepas.",
            1
        )

        store.save(VAULT, conversation)

        assertEquals(
            conversation,
            store.load(VAULT)
        )
    }

    // A history written before step 3 holds, for each turn, only its answer and its sources.
    @Test
    fun `a history of the format before is read once as turns that only answered`() = runBlocking {
        store.save(VAULT, Conversation())

        folder.listDirectoryEntries().single().writeText(
            """{"version":1,"turns":[{"question":"¿Cuánta agua lleva la masa?","scope":"FOLDER",""" +
                """"scopeName":"Recipes","outcome":"ANSWERED","answer":"Dos tazas y media [1].","sources":""" +
                """[{"number":1,"note":"Recipes/Arepas.md","first":10,"last":42,"text":"2½ cups of warm """ +
                """water","headingPath":["Arepas","Ingredients"]}]}]}"""
        )

        assertEquals(
            Conversation(listOf(turn)),
            store.load(VAULT)
        )
    }

    // A chat saved when an item could hold what a tool gave back, and where it came from.
    @Test
    fun `a turn that holds a tool's result and origins is read with its other items`() = runBlocking {
        store.save(VAULT, Conversation())

        folder.listDirectoryEntries().single().writeText(
            """{"version":2,"turns":[{"question":"what is new?","scope":"VAULT","outcome":"ACTED","items":[""" +
                """{"type":"result","text":"read","origin":"VAULT"},""" +
                """{"type":"call","name":"read","target":"Soil","origin":null}]}]}"""
        )

        assertEquals(
            listOf<TurnItem>(TurnItem.Call("read", "Soil")),
            store
                .load(VAULT)
                .turns
                .single()
                .items
        )
    }

    // The macOS smoke of 2026-11-12: two saves at once shared the partial file, and the second found it moved away.
    @Test
    fun `saves at the same time each land, and none fails on the other's partial file`() = runBlocking {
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
                            VAULT,
                            Conversation(List(count) { turn })
                        )
                    }
                }.awaitAll()
        } finally {
            Logger.setLogWriters(platformLogWriter())
        }

        assertEquals(emptyList(), failures)
    }

    // The code review of 2026-12-20: Windows refuses to replace a file while it is read, and the history was moved
    // in place once, so a save while the chat read it was lost.
    @Test
    fun `a save the system refuses for a moment lands when tried again`() = runBlocking {
        storeOn(FileSystem.SYSTEM.refusingMoves(2)).save(
            VAULT,
            Conversation(listOf(turn))
        )

        assertEquals(
            listOf(turn),
            store.load(VAULT).turns
        )
    }

    private fun storeOn(fileSystem: FileSystem) = FileChatHistoryStore(
        fileSystem,
        folder.toOkioPath(),
        JvmAppDispatchers()
    )

    private companion object {
        const val VAULT = "/home/someone/Notes"
        const val OTHER = "/home/someone/Work"
        const val SAVES = 40
    }
}
