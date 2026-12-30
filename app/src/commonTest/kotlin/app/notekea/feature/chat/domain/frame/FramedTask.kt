package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.feature.chat.domain.turn.TurnTask

internal fun entriesOf(vararg lines: String): List<FrameEntry> = lines.map { FrameEntry(it) }

internal fun candidate(
    path: String,
    entries: List<String> = emptyList(),
    sections: Map<String, String> = emptyMap(),
    isTalkedAbout: Boolean = false
) = FrameCandidates.Candidate(
    RelativePath(path),
    "",
    entries.map { FrameEntry(it, sections[it].orEmpty()) },
    isTalkedAbout = isTalkedAbout,
    body = entries.sortedBy { it in sections }.flatMap { line -> listOfNotNull(sections[line]?.let { "# $it" }, line) }
)

internal suspend fun TaskFramer.framed(
    engine: FakeLlmEngine,
    task: TurnTask,
    candidates: List<FrameCandidates.Candidate>,
    replies: Map<String, String>,
    isChange: Boolean = true,
    today: String? = null,
    memory: List<MemoryLine> = emptyList()
): TaskFrame? {
    engine.reply = { messages -> replies[messages.first().text].orEmpty() }
    return frameOf(task, candidates, memory, isChange, today)
}
