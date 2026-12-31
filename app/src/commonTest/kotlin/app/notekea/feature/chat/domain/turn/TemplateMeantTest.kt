package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.files.RelativePath
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class TemplateMeantTest {
    private val engine = FakeLlmEngine().apply { reply = { RouteReply.of("ask") } }
    private val offered = mutableListOf<List<String>>()

    private val frames = object : FrameSource {
        override suspend fun of(
            task: TurnTask,
            vaultPath: String,
            notes: Collection<NoteEntry>,
            memory: List<MemoryLine>,
            isChange: Boolean,
            near: List<RelativePath>,
            isScoped: Boolean,
            today: String?
        ) = null.also { offered += notes.map { it.file.path.value } }
    }

    private suspend fun offeredFor(task: String, open: RelativePath? = null, scope: Set<RelativePath>? = null) =
        loopTurn(
            engine,
            NoteTextCache(FakeNoteContentStore()),
            Toolsets(mapOf(WorkKind.ASK to listOf(AnswerTool()))),
            frames
        )(
            TurnTask(task),
            VAULT,
            listOf(entry(MEETING), entry(TEMPLATE)),
            ActionContext("2026-12-30"),
            open,
            scope
        ).toList().let { offered.last() }

    @Test
    fun `a template is not among the notes a task may mean, unless it is named as one or asked over`() = runTest {
        val template = RelativePath(TEMPLATE)
        val both = listOf(MEETING, TEMPLATE)

        assertEquals(
            listOf(listOf(MEETING), both, both, both, listOf(TEMPLATE)),
            listOf(
                offeredFor("what did the meeting decide?"),
                offeredFor("what does the meeting template hold?"),
                offeredFor("what does Templates/Meeting hold?"),
                offeredFor("what does this hold?", template),
                offeredFor("what does this hold?", scope = setOf(template))
            )
        )
    }

    private companion object {
        const val MEETING = "Meetings/Meeting 2026-12-29 16.30.md"
        const val TEMPLATE = "Templates/Meeting.md"
    }
}
