package app.notekea.feature.chat.domain.context

import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LongText
import kotlin.math.pow

class ContextBudget(
    private val llmEngine: LlmEngine,
    private val tokens: Int,
    private val fixed: String,
    private val replyTokens: Int,
    private val memory: StepMemory? = null,
    private val need: String = "",
    private val space: String = ""
) {
    private val counted = mutableMapOf<String, Int>()
    private val stored = mutableSetOf<Int>()

    /** [droppedBefore] stays dropped, so the prompt's start does not change at every move. */
    suspend fun fit(entries: List<String>, droppedBefore: Int = 0): FittedContext {
        val room = tokens - countOf(fixed) - replyTokens - MARGIN_TOKENS
        val sizes = entries.map { countOf(it) }
        val most = (entries.size - 1).coerceAtLeast(0)
        val before = droppedBefore.coerceAtMost(most)
        val isOver = sizes.drop(n = before).sum() > room

        // Drop down to a share of the room, not its edge, so the next entries fit without dropping again.
        val dropped = if (!isOver) {
            before
        } else {
            (before..most).firstOrNull {
                sizes.drop(n = it).sum() <= room * KEPT_SHARE
            } ?: most
        }

        val line = droppedLine(count = dropped, canRecall = memory != null).takeIf { dropped > 0 }

        val lineTokens = if (line == null) 0 else countOf(line)

        val kept = keptOf(entries.drop(dropped), room - lineTokens)

        if (line == null) {
            return FittedContext(kept, 0)
        }

        val recalled = recalledOf(
            entries,
            dropped,
            room - kept.sumOf { countOf(it) } - countOf(line)
        )

        return FittedContext(listOfNotNull(line, recalled) + kept, dropped)
    }

    // A newest entry over the room would overflow the call, which reads as an unreadable reply, so it is cut.
    private suspend fun keptOf(entries: List<String>, room: Int): List<String> {
        val newest = entries.singleOrNull() ?: return entries
        val size = countOf(newest)
        if (size <= room) return entries

        val share = room.coerceAtLeast(minimumValue = 0).toDouble() / size

        val cut = (0..MOST_CUTS)
            .map {
                val length = newest.length * share * CUT_STEP.pow(it)
                newest.take(n = length.toInt()) + CUT
            }.firstOrNull {
                countOf(text = it) <= room
            } ?: CUT

        return listOf(cut)
    }

    suspend fun forget() {
        memory?.forget(space)
    }

    suspend fun recalled(about: String, entries: List<String>, hidden: Set<Int>): String? {
        if (hidden.isEmpty()) return null

        val parts = partsOf(
            entries,
            hidden,
            about,
            RECALL_TOKENS
        ) ?: return "recall \"$about\": nothing about it in the earlier results. Look it up again if it is needed."

        return "recall \"$about\", from the earlier results:\n$parts"
    }

    private suspend fun recalledOf(
        entries: List<String>,
        dropped: Int,
        free: Int
    ): String? = partsOf(
        entries,
        (0 until dropped).toSet(),
        need,
        free - countOf(RECALLED)
    )?.let {
        RECALLED + it
    }

    private suspend fun partsOf(
        entries: List<String>,
        hidden: Set<Int>,
        need: String,
        room: Int
    ): String? {
        val memory = memory ?: return null

        entries
            .indices
            .filterNot {
                it in stored
            }.forEach {
                memory.keep(
                    space,
                    it,
                    StepChunks.of(entries[it])
                )

                stored += it
            }

        val ranked = memory.ranked(
            space,
            need,
            hidden,
            MOST_RECALLED
        )

        val chosen = ranked.fold(emptyList<Pair<StepChunk, String>>()) { taken, chunk ->
            val text = StepChunks
                .of(entry = entries[chunk.entry])
                .getOrNull(chunk.chunk)
                ?: return@fold taken

            val used = taken.sumOf { countOf(it.second) }
            val isRoomy = used + countOf(text) <= room

            if (isRoomy) taken + (chunk to text) else taken
        }

        if (chosen.isEmpty()) return null

        return chosen
            .sortedWith(compareBy({ it.first.entry }, { it.first.chunk }))
            .groupBy { it.first.entry }
            .map { (entry, chunks) ->
                val heading = StepChunks.headingOf(entries[entry])

                "From step ${entry + 1}, $heading:\n" + chunks
                    .joinToString("\n(…)\n") { it.second }
            }.joinToString("\n\n")
    }

    private suspend fun countOf(text: String): Int = counted
        .getOrPut(text) { llmEngine.countTokens(text) }

    companion object {
        private const val MARGIN_TOKENS = 64
        private const val MOST_RECALLED = 24
        private const val RECALL_TOKENS = 1_200

        const val RECALLED =
            "(Kept aside from those earlier results, the parts this task needs, in their steps' order:)\n"
        private const val KEPT_SHARE = 0.75

        const val CUT = LongText.CUT

        private const val CUT_STEP = 0.9
        private const val MOST_CUTS = 20

        fun droppedLine(count: Int, canRecall: Boolean = false): String =
            "(The $count earliest results are no longer shown, to keep within what can be read. " +
                if (canRecall) {
                    "They are kept: recall what you need from them, rather than reading or searching again.)"
                } else {
                    "Their finds are in the answer so far; look one up again only if it is needed.)"
                }
    }
}
