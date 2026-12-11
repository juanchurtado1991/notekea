package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.ChatHistoryStore
import app.notekea.chat.domain.conversation.Conversation
import app.notekea.chat.domain.conversation.ConversationMemory
import app.notekea.chat.domain.conversation.TurnNotes
import app.notekea.chat.domain.language.ReplyLanguage
import app.notekea.chat.domain.language.SpokenLanguage
import app.notekea.chat.presentation.model.ChatEntry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * What the chat keeps: its conversation in the vault's history ([historyStore], the last [MAX_TURNS] turns, from the
 * moment each is asked) and what the model is given of it ([memory]), which the last answer fills and which is
 * compacted by itself once full, when asked, or before a question asked after a while, as a new session starts.
 */
internal class ChatKeeping(
    private val vaultPath: String,
    private val historyStore: ChatHistoryStore,
    private val memory: ConversationMemory,
    private val clock: Clock,
    private val host: ChatHost
) {
    private var compaction: Job? = null
    private var summary: String? = null
    private var compactedThrough = NONE

    // When the last question was asked: a chat left for a while, or one from an earlier session, is compacted first.
    private var lastAsked: Instant? = null

    // One write of the history at a time, each of the conversation as it stands then: the last one on disk is the
    // newest, however long an earlier one takes (the code review of 2026-12-01).
    private val writing = Mutex()

    // Review 2026-12-11: a turn asked before the history was read took the first id, before the turns read, and its
    // write could replace the history. The turns read take the ids below [FIRST_NEW_ID]; writes wait for the read.
    private val loaded = CompletableDeferred<Unit>()

    /** The chat of an earlier session as entries, numbered from 0; its next question compacts it first. */
    suspend fun load(): List<ChatEntry> = try {
        val kept = historyStore.load(vaultPath = vaultPath).last(count = MAX_TURNS)

        val entries = kept.turns.mapIndexed { index, turn ->
            ChatEntry.of(
                turn = turn,
                id = index.toLong()
            )
        }

        summary = kept.summary
        compactedThrough = entries.getOrNull(index = kept.compacted - 1)?.id ?: NONE
        if (entries.isNotEmpty()) lastAsked = Instant.DISTANT_PAST
        entries
    } finally {
        loaded.complete(value = Unit)
    }

    /** What the question asked as entry [id] is given of the chat before it. */
    fun historyBefore(id: Long): List<ChatExchange> {
        val before = host.state.value.entries.filter { it.id < id }
        return memory.historyOf(conversation = conversationOf(entries = before))
    }

    /** The notes the last answer before entry [id] wrote, changed or cited: what its "that note" may mean. */
    fun lastNotesBefore(id: Long): List<String> = host
        .state
        .value
        .entries
        .lastOrNull {
            it.id < id && it.isKept
        }
        ?.let { TurnNotes.of(turn = it.toTurn()) }
        .orEmpty()

    /** The properties the last answer before entry [id] set: what a follow-up's "also" carries on. */
    fun lastPropertiesBefore(id: Long): List<String> = lastKeptBefore(id = id)
        ?.let { TurnNotes.propertiesOf(turn = it.toTurn()) }
        .orEmpty()

    /** The entry before entry [id]: its request is the one a message that only goes on with it completes. */
    fun lastKeptBefore(id: Long): ChatEntry? = host.state.value.entries.lastOrNull {
        it.id < id && it.isKept
    }

    /** The language the chat replies to [message] in: its own, or the chat's before it when too short to tell. */
    fun languageOf(message: String, id: Long): ReplyLanguage = ReplyLanguage.named(
        language = SpokenLanguage.inChat(text = message, history = historyBefore(id = id))
    )

    /** The memory's use after the last answer; compacted when full or [isAsked]. */
    fun remember(isAsked: Boolean = false) {
        val usage = usage()
        host.reduce { it.copy(contextUsage = usage) }
        val isDue = (isAsked || usage >= 1f) && compaction?.isActive != true
        if (!isDue) return
        compaction = host.launch { compacted() }
    }

    /** The chat so far written into its summary before a question asked after a while; the history read first. */
    suspend fun compactIfIdle() {
        loaded.await()
        val now = clock.now()

        val isIdle = lastAsked?.let {
            now - it >= IDLE
        } == true

        lastAsked = now
        val isDue = isIdle && compaction?.isActive != true
        if (!isDue) return

        // Review 2026-12-11: run as the [compaction], so Compact pressed meanwhile starts no second one.
        val running = host.launch { compacted() }
        compaction = running
        running.join()
    }

    /** The conversation written to the vault's history; the memory measured again first. */
    fun save() {
        remember()
        keep()
    }

    /** The conversation written as it stands, a turn under way with it: closed now, the app shows it as stopped. */
    fun keep() {
        host.launch {
            writing.withLock {
                loaded.await()

                val conversation =
                    conversationOf(entries = host.state.value.entries).last(count = MAX_TURNS)

                historyStore.save(vaultPath = vaultPath, conversation = conversation)
            }
        }
    }

    /** Nothing kept: the memory and the vault's history emptied. */
    fun clear() {
        // A compaction still running would bring the cleared chat back as its summary.
        compaction?.cancel()
        compaction = null
        summary = null
        compactedThrough = NONE

        host.launch {
            writing.withLock {
                loaded.await()
                historyStore.clear(vaultPath = vaultPath)
            }
        }
    }

    private fun usage(): Float =
        memory.usageOf(conversation = conversationOf(entries = host.state.value.entries))

    private fun conversationOf(entries: List<ChatEntry>): Conversation {
        val kept = entries.filter { it.isKept }

        return Conversation(
            turns = kept.map { it.toTurn() },
            summary = summary,
            compacted = kept.count { it.id <= compactedThrough }
        )
    }

    // The ring says Compacting only while this runs: ended, failed or cancelled, it says the memory again (the
    // Auto-Test on the real app, 2026-11-11, found it stuck on Compacting).
    private suspend fun compacted() {
        host.reduce { it.copy(isCompacting = true) }

        try {
            val kept = host.state.value.entries.filter { it.isKept }
            val after = memory.compact(conversation = conversationOf(entries = kept))
            summary = after.summary
            compactedThrough = kept.getOrNull(index = after.compacted - 1)?.id ?: NONE
        } finally {
            val usage = usage()
            host.reduce { it.copy(isCompacting = false, contextUsage = usage) }
        }
    }

    companion object {
        private const val MAX_TURNS = 100

        /** The first id of a turn asked in this session: the history read holds [MAX_TURNS] turns at most. */
        const val FIRST_NEW_ID = MAX_TURNS.toLong()
        const val NONE = -1L
        val IDLE = 30.minutes
    }
}
