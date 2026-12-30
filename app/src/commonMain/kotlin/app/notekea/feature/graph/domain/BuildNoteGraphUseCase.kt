package app.notekea.feature.graph.domain

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.text.NoteTextCache
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class BuildNoteGraphUseCase(
    private val noteTextCache: NoteTextCache,
    private val linkFinder: LinkFinder,
    private val dispatchers: AppDispatchers
) {
    suspend operator fun invoke(vaultPath: String, notes: Collection<NoteEntry>): NoteGraph {
        val texts = noteTextCache.textsOf(vaultPath, notes)

        return withContext(dispatchers.default) {
            val paths = notes.map { it.file.path }
            val resolver = LinkResolver(paths)
            val edges = LinkedHashSet<GraphEdge>()

            texts.forEach { (source, text) ->
                ensureActive()

                linkFinder.find(markdown = text.body).forEach { link ->
                    val target = resolver.closest(link, source)

                    if (target != null && target != source) {
                        edges += GraphEdge.between(source, target)
                    }
                }
            }

            val counts = countsOf(edges)

            NoteGraph(
                paths.map {
                    GraphNode(it, counts[it] ?: 0)
                },
                edges.toList()
            )
        }
    }

    private fun countsOf(edges: Collection<GraphEdge>): Map<RelativePath, Int> {
        val counts = HashMap<RelativePath, Int>()

        edges.forEach { edge ->
            counts[edge.first] = (counts[edge.first] ?: 0) + 1
            counts[edge.second] = (counts[edge.second] ?: 0) + 1
        }

        return counts
    }
}
