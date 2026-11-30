package app.notekea.chat.eval

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.loop.FrameInputs
import app.notekea.chat.domain.loop.TaskFramer
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteFixtures
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The frame's recorded decisions on the exams, replayed in seconds with no model (`docs/loop-frame-plan.md`, step
 * 1): it lists every task whose frame decides otherwise now, or asks the model something it was never asked. It
 * judges nothing right or wrong; a change that is meant is recorded again with [FrameSnapshotChatModelTest].
 */
class FrameSnapshotTest {
    private val vaults = File("../smoke-data/vaults")

    @Test
    fun `every recorded frame decides as it did`() = runBlocking {
        val changes = FrameSnapshots.readAll().flatMap { vault -> changesOf(vault = vault) }

        assertEquals(
            expected = emptyList(),
            actual = changes,
            message = "${changes.size} frames changed; if meant, record them again (FrameSnapshotChatModelTest)"
        )
    }

    private suspend fun changesOf(vault: FrameSnapshots.Vault): List<String> {
        val notes = vault.notes.map { NoteFixtures.entry(path = it.value) }
        val folder = File(vaults, vault.name)

        val texts = vault
            .notes
            .filter { it.isMarkdown }
            .associateWith { path ->
                val file = File(folder, path.value)
                if (file.isFile) NoteDocument.fromText(text = file.readText()).body.trim() else ""
            }

        return vault.records.mapNotNull { record ->
            val replies = ReplayedReplies(replies = record.replies)
            val framer = TaskFramer(llmEngine = replies, modelJson = GhostModelJson())
            val shown = FrameInputs.pathsOf(inputs = record.inputs, notes = notes).toSet()

            val frame = FrameInputs.frameOf(
                framer,
                record.inputs,
                notes,
                texts.filterKeys {
                    it in shown
                }
            )

            val decision = FrameSnapshots.decisionOf(frame = frame)
            val task = "${vault.name} | ${record.inputs.task}"

            when {
                replies.missing.isNotEmpty() -> "$task: asks something new: ${replies.missing.first()}"
                decision != record.decision -> "$task: was ${record.decision}; now $decision"
                else -> null
            }
        }
    }
}
