package app.notekea.chat.data

import app.notekea.chat.domain.context.StepChunk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The turn's steps in SQLite's full-text table, ranked by BM25. */
class SqliteStepMemoryTest {
    private val memory = SqliteStepMemory()

    @Test
    fun `the parts that match the need come back, the best first, a word matched by its start`() = runTest {
        memory.keep(
            "turn",
            0,
            listOf("fetch athenify", "Técnicas para memorizar: repetición espaciada.", "Precio y planes.")
        )

        memory.keep(
            "turn",
            1,
            listOf("read Applied statistics", "The z-score and the p value.")
        )

        assertEquals(
            listOf(
                StepChunk(0, 1)
            ),
            memory.ranked(
                "turn",
                "investiga las mejores técnicas para memorizar",
                setOf(0, 1),
                5
            )
        )
    }

    @Test
    fun `only the asked results and the turn's own space are ranked, and a forgotten turn holds nothing`() = runTest {
        memory.keep(
            "a",
            0,
            listOf("compost", "Greens and browns for compost.")
        )

        memory.keep(
            "b",
            0,
            listOf("compost", "Compost in a bin.")
        )

        val asked = memory.ranked("a", "compost", setOf(1), 5)

        memory.forget("a")

        val forgotten = memory.ranked(
            "a",
            "compost",
            setOf(0),
            5
        )

        val other = memory.ranked("b", "compost", setOf(0), 5)

        assertEquals(
            listOf(
                emptyList(),
                emptyList(),
                listOf(StepChunk(0, 0), StepChunk(0, 1))
            ),
            listOf(asked, forgotten, other.sortedBy { it.chunk })
        )
    }

    // A list of English and Spanish words left the need empty, and nothing was found.
    @Test
    fun `a need of common words alone finds the parts that write them, the rarest first`() = runTest {
        memory.keep(
            "turn",
            0,
            listOf("read Concert", "The notes of the melody are high.", "The stage is small.", "Doors open at eight.")
        )

        assertEquals(
            listOf(StepChunk(0, 1), StepChunk(0, 2)),
            memory.ranked("turn", "find the notes", setOf(0), 5)
        )
    }

    // A part under a fifth of the best one's rank was left out, though there was room for it.
    @Test
    fun `parts that share only the words most parts have come last, and none is left out while they fit`() = runTest {
        memory.keep(
            "turn",
            0,
            listOf(
                "read Garten",
                "Der Zaun ist alt und die Farbe blättert ab.",
                "Die Hecke wächst, und die Vögel kommen.",
                "Die Tomaten brauchen viel Sonne."
            )
        )

        memory.keep(
            "turn",
            1,
            listOf(
                "read Reise",
                "Die Fähre geht am Montag, und das Hotel liegt am Hafen.",
                "Das Museum schließt früh."
            )
        )

        val ranked = listOf(5, 1).map {
            memory.ranked("turn", "was brauchen die Tomaten und die Sonne?", setOf(0, 1), it)
        }

        assertEquals(
            listOf(
                StepChunk(0, 3),
                setOf(StepChunk(0, 1), StepChunk(0, 2), StepChunk(0, 3), StepChunk(1, 1)),
                listOf(StepChunk(0, 3))
            ),
            listOf(ranked.first().first(), ranked.first().toSet(), ranked.last())
        )
    }

    // The hidden part ranked under a fifth of one still shown, and was never given back.
    @Test
    fun `a hidden part is not left out for one still shown that says more`() = runTest {
        memory.keep(
            "turn",
            0,
            listOf(
                "Tomaten pflanzen: Tomaten brauchen Sonne, Wasser und Dünger.",
                "Tomaten gießen: Wasser am Morgen, Dünger im Juni, volle Sonne."
            )
        )

        memory.keep(
            "turn",
            1,
            listOf(
                "read Garten",
                "Der Zaun am Garten ist alt, und das Tor klemmt seit dem Winter; die Leiter steht im Schuppen " +
                    "neben dem Dünger."
            )
        )

        memory.keep(
            "turn",
            2,
            listOf(
                "Das Museum schließt früh.",
                "Die Fähre geht am Montag.",
                "Das Hotel liegt am Hafen.",
                "Der Zug hält in Graz."
            )
        )

        val ranked = listOf(setOf(0, 1) to 5, setOf(1) to 1).map { (hidden, most) ->
            memory.ranked("turn", "Tomaten Sonne Wasser Dünger", hidden, most)
        }

        assertEquals(
            listOf(listOf(StepChunk(0, 0), StepChunk(0, 1), StepChunk(1, 1)), listOf(StepChunk(1, 1))),
            ranked
        )
    }

    // The evaluation runs four turns at once: one turn's parts weighed the words of another's (2026-12-01).
    @Test
    fun `a turn's parts rank the same whatever another turn running beside it keeps`() = runTest {
        val own = listOf("beta stone", "gamma stone")
        keptIn("a", own)
        val alone = rankedOfA()

        val other = List(20) { "beta $it" }
        keptIn("b", other)
        val beside = rankedOfA()

        assertEquals(
            listOf(StepChunk(0, 0), StepChunk(0, 1)),
            beside.takeIf { it == alone }
        )
    }

    private suspend fun keptIn(space: String, chunks: List<String>) = memory.keep(space, 0, chunks)

    private suspend fun rankedOfA() = memory.ranked(
        "a",
        "beta gamma",
        setOf(0),
        5
    )
}
