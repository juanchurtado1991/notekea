package app.notekea.search.eval

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.notes.data.LuceneVectorIndex
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.index.ChunkNoteUseCase
import app.notekea.core.notes.domain.text.NoteSections
import app.notekea.core.notes.domain.text.OutlineFinder
import app.notekea.feature.search.domain.index.FakeIndexStateStore
import app.notekea.feature.search.domain.index.IndexVaultUseCase
import app.notekea.feature.search.domain.index.PlanIndexUseCase
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.flow.last

/**
 * A sample vault of `smoke-data` indexed for an evaluation, as the app indexes it: its [notes], their texts in
 * [store] and the real [index]. The notes are the ones committed, so local edits to `smoke-data` change no number.
 */
class EvalVault(
    val path: String,
    val notes: List<NoteEntry>,
    val store: FakeNoteContentStore,
    val index: LuceneVectorIndex
) {
    companion object {
        private const val MARKDOWN_SUFFIX = ".md"
        private const val VAULTS_FOLDER = "smoke-data/vaults"

        /** [vault] as committed, indexed with [embedder]. */
        suspend fun of(
            vault: String,
            embedder: TextEmbedder,
            dispatchers: AppDispatchers
        ): EvalVault {
            val store = FakeNoteContentStore()
            val root = "$VAULTS_FOLDER/$vault/"

            val notes = committed(vault = vault).map { (path, text) ->
                store.texts[path] = text
                val file = NoteFile(path, text.length.toLong(), null)
                NoteEntry(file, NoteMetadata.NONE)
            }

            val index = LuceneVectorIndex(Files.createTempDirectory("notekea-eval").toString(), dispatchers)

            val path = File(root).canonicalPath

            IndexVaultUseCase(
                planIndex = PlanIndexUseCase(),
                chunkNote = ChunkNoteUseCase(
                    NoteSections(OutlineFinder())
                ),
                noteContentStore = store,
                textEmbedder = embedder,
                vectorIndex = index,
                indexStateStore = FakeIndexStateStore()
            )(
                path,
                notes.map { it.file }
            ).last()

            return EvalVault(path, notes, store, index)
        }

        /** The Markdown notes of [vault] as committed, by their paths in it, without indexing them. */
        fun committed(vault: String): Map<RelativePath, String> {
            val root = "$VAULTS_FOLDER/$vault/"

            return git("ls-files", "-z", "--", root)
                .split('\u0000')
                .filter { it.endsWith(MARKDOWN_SUFFIX) }
                .associate { file ->
                    RelativePath(value = file.removePrefix(root)) to git("show", "HEAD:$file")
                }
        }

        /** The output of `git [arguments]`, run at the repository's root (the tests run in `app`). */
        private fun git(vararg arguments: String): String {
            val process = ProcessBuilder(listOf("git") + arguments)
                .directory(File("..").canonicalFile)
                .redirectErrorStream(false)
                .start()

            val output = process.inputStream.readBytes().decodeToString()

            check(process.waitFor() == 0) { "git ${arguments.first()} failed" }

            return output
        }
    }
}
