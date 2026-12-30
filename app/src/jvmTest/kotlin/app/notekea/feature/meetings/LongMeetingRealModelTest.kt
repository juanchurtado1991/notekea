package app.notekea.feature.meetings

import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.data.LlamaTextEmbedder
import app.notekea.core.notes.data.LuceneVectorIndex
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.index.embedChunks
import app.notekea.core.notes.domain.text.NoteSections
import app.notekea.core.notes.domain.text.OutlineFinder
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.meetings.domain.MeetingText
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.MeetingWords
import app.notekea.feature.meetings.domain.SoundFrames
import app.notekea.feature.meetings.domain.SpeechTurn
import app.notekea.feature.meetings.domain.TurnWords
import java.nio.file.Files
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

/** What the chat reads to answer about a note is what this search gives it. */
class LongMeetingRealModelTest {
    private val dispatchers = JvmAppDispatchers()

    @Test
    fun `what was said once in two hours is found by asking for it`() = runBlocking {
        val folder = Files.createTempDirectory("notekea-meeting")

        val embedder = LlamaTextEmbedder(
            System.getProperty("notekea.embedding.model"),
            folder.toString()
        )

        val index = LuceneVectorIndex(folder.toString(), dispatchers)
        val text = transcript()
        val chunks = assertNotNull(
            embedChunks(embedder, "Meeting", ChunkNoteUseCase(NoteSections(OutlineFinder()))(NOTE, text)).valueOrNull()
        )

        assertTrue(chunks.size > 2 * CANDIDATES, "Only ${chunks.size} parts: every one would be found")
        index.put(VAULT, NOTE, chunks.map { it.first }, chunks.map { it.second })

        val lost = QUESTIONS.filterNot { (question, said) ->
            val vector = assertNotNull(embedder.embed(listOf(question)).valueOrNull()).single()
            val hits = assertNotNull(index.search(VAULT, question, vector, CANDIDATES, null).valueOrNull())
            hits.any { SAID.getValue(said) in text.substring(it.range) }
        }

        embedder.close()
        assertEquals(emptyMap(), lost)
    }

    private fun transcript(): String {
        val random = Random(7)

        val turns = List(TURNS) { index ->
            val start = index * TURN_SECONDS * SoundFrames.FRAMES_PER_SECOND
            val voice = if (index % 3 == 0) MeetingVoice.YOU else MeetingVoice.OTHERS

            val talk = List(3) {
                "${WHO.random(random)} ${DID.random(random)} ${WHAT.random(random)}."
            }.joinToString(" ")

            val frames = start until start + TURN_SECONDS * SoundFrames.FRAMES_PER_SECOND
            TurnWords(SpeechTurn(voice, frames), listOfNotNull(talk, SAID[index]).joinToString(" "))
        }

        val voices = mapOf(MeetingVoice.OTHERS to "Others", MeetingVoice.YOU to "You")
        return MeetingText.of(turns, MeetingWords("", "", voices, ""))
    }

    private companion object {
        const val VAULT = "/vault"
        const val TURNS = 480
        const val TURN_SECONDS = 15

        // As many as the chat looks at (PassageSearch).
        const val CANDIDATES = 20
        val NOTE = RelativePath("Meetings/Meeting.md")

        val SAID = mapOf(
            37 to "The new office opens on the ninth of March in Medellín.",
            251 to "We agreed that nobody will be hired until the summer.",
            466 to "The supplier of the packaging raised its price by twelve percent."
        )

        val QUESTIONS = mapOf(
            "When does the new office open?" to 37,
            "¿Cuándo se contrata a alguien más?" to 251,
            "How much more does the packaging cost now?" to 466
        )

        val WHO = listOf("The design team", "Marta", "The client", "Our partner", "Support", "The lawyer", "Everyone")
        val DID = listOf("went over", "asked again about", "is still finishing", "wants to change", "sent me", "liked")
        val WHAT = listOf(
            "the draft of the contract",
            "the photos for the website",
            "the list of open questions",
            "the report from last week",
            "the colors of the catalogue",
            "the plan for the training days",
            "the answers to the survey",
            "the agenda of the visit"
        )
    }
}
