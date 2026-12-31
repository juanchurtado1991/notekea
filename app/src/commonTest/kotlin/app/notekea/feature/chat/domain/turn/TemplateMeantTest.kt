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
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class TemplateMeantTest {
    private val engine = FakeLlmEngine().apply { reply = { RouteReply.of("ask") } }
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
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

    private suspend fun offeredFor(
        task: String,
        open: RelativePath? = null,
        scope: Set<RelativePath>? = null,
        lastNotes: List<String> = emptyList()
    ) = loopTurn(
        engine,
        cache,
        Toolsets(listOf(WorkKind.ASK, WorkKind.ORGANIZE).associateWith { listOf(AnswerTool()) }),
        frames
    )(
        TurnTask(task),
        VAULT,
        listOf(entry(MEETING), entry(TEMPLATE), entry(VaultGuide.MEMORY.value)),
        ActionContext("2026-12-30", lastNotes = lastNotes),
        open,
        scope
    ).toList().let { offered.last() }

    @Test
    fun `a question is not about a template, unless it names it as one or is asked over it`() = runTest {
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

    @Test
    fun `a template the last answer was about, or one the memory names, may be meant`() = runTest {
        val ofLast = offeredFor("and how many parts has it?", lastNotes = listOf("Templates/Meeting"))
        assertEquals(both, ofLast)

        cache.close(VAULT)
        store.texts[VaultGuide.MEMORY] = "## People and names\n- \"my format\" is [[Templates/Meeting]]"
        assertEquals(both, offeredFor("what does my format hold?"))
    }

    @Test
    fun `a change may be of a template, whatever it is called`() = runTest {
        engine.reply = { RouteReply.of("organize") }
        assertEquals(both, offeredFor("borra la agenda de la plantilla Meeting"))
    }

    @Test
    fun `a request that could not be read may be a change, so no template is left out`() = runTest {
        engine.reply = { "not read" }
        assertEquals(both, offeredFor("borra la agenda de la plantilla Meeting"))
    }

    private companion object {
        const val MEETING = "Meetings/Meeting 2026-12-29 16.30.md"
        const val TEMPLATE = "Templates/Meeting.md"
        val template = RelativePath(TEMPLATE)
        val both = listOf(MEETING, TEMPLATE)
    }
}
