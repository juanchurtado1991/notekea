package app.notekea.feature.query.domain.save

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.feature.query.domain.VaultQuery

class SaveQueryUseCase(
    private val noteContentStore: NoteContentStore,
    private val applyLinkUpdates: ApplyLinkUpdatesUseCase,
    private val queryYaml: QueryYaml
) {
    suspend operator fun invoke(
        vaultPath: String,
        path: RelativePath,
        query: VaultQuery
    ): QuerySave {
        val original = noteContentStore.read(vaultPath, path) ?: return QuerySave.Failed

        val document = NoteDocument.fromText(original)
        val block = blockOf(query)
        if (block in document.body) return QuerySave.AlreadyThere

        val rewrite = NoteRewrite(
            path,
            original,
            document.withAppended(block).toText()
        )

        val saved = applyLinkUpdates.ifUnchanged(vaultPath, rewrite)

        return saved?.let { QuerySave.Written(it) } ?: QuerySave.Failed
    }

    private fun blockOf(query: VaultQuery): String = listOf(
        MarkdownSyntax.QUERY_FENCE,
        queryYaml.write(query),
        MarkdownSyntax.FENCE
    ).filter { it.isNotEmpty() }
        .joinToString(StringPatterns.NEW_LINE)
}
