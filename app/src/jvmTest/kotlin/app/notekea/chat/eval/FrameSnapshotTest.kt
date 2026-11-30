package app.notekea.chat.eval

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.loop.FrameInputs
import app.notekea.chat.domain.loop.TaskFramer
import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.notes.data.GhostFrontmatterParser
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteFixtures
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.tree.data.OkioNoteMetadataReader
import kotlinx.coroutines.runBlocking
import okio.FileSystem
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
    private val reader =
        OkioNoteMetadataReader(FileSystem.SYSTEM, JvmAppDispatchers(), GhostFrontmatterParser())

    @Test
    fun `every recorded frame decides as it did`() = runBlocking {
        val replayed = FrameSnapshots.readAll().map { vault ->
            vault to replayedOf(vault = vault)
        }

        val changes = replayed.flatMap { (_, frames) ->
            frames.mapNotNull { it.change }
        }

        // A change that is meant, and asks the model nothing new, is accepted with NOTEKEA_FRAMES_ACCEPT=true.
        val isAccepted = System.getenv(ACCEPT) == "true" && changes.none { NEW_QUESTION in it }

        if (isAccepted) {
            replayed.forEach { (vault, frames) ->
                FrameSnapshots.write(vault.copy(records = frames.map { it.record }))
            }

            return@runBlocking
        }

        assertEquals(
            expected = emptyList(),
            actual = changes,
            message = "${changes.size} frames changed; if meant, record them again (FrameSnapshotChatModelTest)"
        )
    }

    private suspend fun replayedOf(vault: FrameSnapshots.Vault): List<Replayed> {
        val folder = File(vaults, vault.name)

        // The properties, tags and tasks of each note, as the index reads them: the frame takes its keys from them.
        val notes = vault.notes.map { path ->
            val metadata = if (path.isMarkdown) reader.read(folder.path, path) else null

            NoteFixtures.entry(
                path = path.value,
                metadata = metadata ?: NoteMetadata.NONE
            )
        }

        val texts = vault
            .notes
            .filter { it.isMarkdown }
            .associateWith { path ->
                val file = File(folder, path.value)
                if (file.isFile) NoteDocument.fromText(text = file.readText()).body.trim() else ""
            }

        return vault.records.map { record ->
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

            val change = when {
                replies.missing.isNotEmpty() -> "$task: $NEW_QUESTION: ${replies.missing.first()}"
                decision != record.decision -> "$task: was ${record.decision}; now $decision"
                else -> null
            }

            Replayed(
                record = record.copy(decision = decision),
                change = change
            )
        }
    }

    // A frame replayed: its record with the decision it comes to now, and what changed, if anything.
    private data class Replayed(
        val record: FrameSnapshots.Record,
        val change: String?
    )

    private companion object {
        const val ACCEPT = "NOTEKEA_FRAMES_ACCEPT"
        const val NEW_QUESTION = "asks something new"
    }
}
