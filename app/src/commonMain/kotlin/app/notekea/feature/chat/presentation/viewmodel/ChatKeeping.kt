package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.ChatHistoryStore
import app.notekea.feature.chat.domain.conversation.Conversation
import app.notekea.feature.chat.domain.conversation.ConversationMemory
import app.notekea.feature.chat.domain.conversation.TurnNote
import app.notekea.feature.chat.domain.conversation.TurnNotes
import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.chat.domain.language.SpokenLanguage
import app.notekea.feature.chat.presentation.model.ChatEntry
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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

    // Stops a compaction that emptied nothing from repeating after every reply.
    private var leftFullAt: Long? = null

    private var lastAsked: Instant? = null

    // One write at a time, each of the current conversation, so the last on disk is the newest.
    private val writing = Mutex()

    // Writes wait for the read, or they could replace the history.
    private val loaded = CompletableDeferred<Unit>()

    suspend fun load(): List<ChatEntry> = try {
        val kept = historyStore.load(vaultPath = vaultPath).last(MAX_TURNS)

        val entries = kept.turns.mapIndexed { index, turn ->
            ChatEntry.of(turn, index.toLong())
        }

        summary = kept.summary
        compactedThrough = entries.getOrNull(kept.compacted - 1)?.id ?: NONE
        if (entries.isNotEmpty()) lastAsked = Instant.DISTANT_PAST
        entries
    } finally {
        loaded.complete(Unit)
    }

    fun historyBefore(id: Long): List<ChatExchange> {
        val before = host.state.value.entries
            .filter { it.id < id }
        return memory.historyOf(conversationOf(before))
    }

    fun lastNotesBefore(id: Long): List<TurnNote> = lastKeptBefore(id)
        ?.let { entry -> TurnNotes.of(entry.toTurn(), host.notes.map { it.file.path }) }
        .orEmpty()

    fun lastPropertiesBefore(id: Long): List<String> = lastKeptBefore(id)
        ?.let { TurnNotes.propertiesOf(it.toTurn()) }
        .orEmpty()

    fun searchedBefore(id: Long): List<String> = host.state.value.entries
        .filter { it.id < id }
        .flatMap { it.searched }

    fun lastKeptBefore(id: Long): ChatEntry? = host.state.value.entries.lastOrNull {
        it.id < id && it.isKept
    }

    fun languageOf(message: String, id: Long): ReplyLanguage = ReplyLanguage.named(
        SpokenLanguage.inChat(message, historyBefore(id))
    )

    fun remember(isAsked: Boolean = false) {
        val usage = usage()
        host.reduce { it.copy(contextUsage = usage) }
        val isRetried = leftFullAt?.let { last -> kept().count { it.id > last } >= ConversationMemory.TURNS } ?: true
        val isDue = (isAsked || (usage >= 1f && isRetried)) && compaction?.isActive != true
        if (!isDue) return
        compaction = host.launch { compacted() }
    }

    suspend fun compactIfIdle() {
        loaded.await()
        val now = clock.now()

        val isIdle = lastAsked?.let {
            now - it >= IDLE
        } == true

        lastAsked = now
        if (!isIdle || compaction?.isActive == true) return
        val running = host.launch { compacted() }
        compaction = running
        running.join()
    }

    fun save() {
        remember()
        keep()
    }

    fun keep() {
        host.launch {
            writing.withLock {
                loaded.await()

                val conversation = conversationOf(entries = host.state.value.entries).last(MAX_TURNS)

                historyStore.save(vaultPath, conversation)
            }
        }
    }

    suspend fun written() = writing.withLock { }

    fun clear() {
        // A compaction still running would bring the cleared chat back as its summary.
        compaction?.cancel()
        compaction = null
        summary = null
        compactedThrough = NONE
        leftFullAt = null

        host.launch {
            writing.withLock {
                loaded.await()
                historyStore.clear(vaultPath)
            }
        }
    }

    private fun kept(): List<ChatEntry> = host.state.value.entries
        .filter { it.isKept }

    private fun usage(): Float = memory.usageOf(conversationOf(host.state.value.entries))

    private fun conversationOf(entries: List<ChatEntry>): Conversation {
        val kept = entries.filter { it.isKept }

        return Conversation(
            kept.map { it.toTurn() },
            summary,
            kept.count { it.id <= compactedThrough }
        )
    }

    private suspend fun compacted() {
        host.reduce { it.copy(isCompacting = true) }

        try {
            val before = kept()
            val after = memory.compact(conversationOf(before))
            summary = after.summary
            compactedThrough = before.getOrNull(after.compacted - 1)?.id ?: NONE
        } finally {
            val usage = usage()
            leftFullAt = kept().lastOrNull()?.id.takeIf { usage >= 1f }
            host.reduce { it.copy(isCompacting = false, contextUsage = usage) }
        }
    }

    companion object {
        private const val MAX_TURNS = 100

        const val FIRST_NEW_ID = MAX_TURNS.toLong()
        private const val NONE = -1L
        private val IDLE = 30.minutes
    }
}
