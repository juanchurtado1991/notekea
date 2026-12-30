package app.notekea.feature.clips.domain.section

import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.core.notes.domain.files.WebSourcesFolder
import app.notekea.core.web.domain.WebHost
import app.notekea.feature.clips.domain.article.PageAddress
import app.notekea.feature.clips.domain.update.UpdatedSection
import app.notekea.feature.clips.domain.update.WebSourceNote
import app.notekea.feature.clips.domain.update.WebSourceNotes

class WebSourceSearch(
    private val notes: WebSourceNotes,
    private val findSection: FindSectionUseCase,
    private val textEmbedder: TextEmbedder
) {
    suspend fun sites(vaultPath: String): List<String> = sectionsOf(vaultPath = vaultPath)
        .mapNotNull { it.index?.source }
        .map { WebHost.of(it) }
        .distinct()

    suspend fun pages(
        vaultPath: String,
        question: String,
        onFound: suspend (pages: Int) -> Unit = {}
    ): List<FoundSourcePage> {
        val candidates = mutableListOf<FoundSourcePage>()

        sectionsOf(vaultPath = vaultPath).take(n = MOST_SECTIONS).forEach { section ->
            candidates += unclipped(section)
            onFound(candidates.size)
        }

        if (candidates.isEmpty()) return emptyList()

        return closest(question, candidates.distinctBy { PageAddress.keyOf(it.url) })
    }

    suspend fun add(
        vaultPath: String,
        pages: List<FoundSourcePage>,
        today: String,
        onPage: suspend (url: String) -> Unit = {}
    ): List<RelativePath> {
        val sections = sectionsOf(vaultPath = vaultPath).associateBy { it.index?.path }

        return pages
            .groupBy { it.section }
            .flatMap { (index, chosen) ->
                val section = sections[index] ?: return@flatMap emptyList()

                UpdatedSection(section, notes, vaultPath, today).add(chosen.map { it.url }, onPage)
            }
    }

    private suspend fun sectionsOf(vaultPath: String): List<SourceSection> = notes
        .sectionsOf(vaultPath = vaultPath, target = WebSourcesFolder.PATH)
        .filter { section ->
            val index = section.index
            index != null && (section.notes.size > 1 || WebSourceNote.hasPages(index.text))
        }.sortedByDescending { it.notes.size }

    private suspend fun unclipped(section: SourceSection): List<FoundSourcePage> {
        val index = section.index ?: return emptyList()

        val known = section.notes.map { PageAddress.keyOf(it.source) }.toSet()

        val levels = WebSourceNote.levelsOf(text = index.text) + 1

        val links = findSection(
            index.source,
            levels.coerceAtMost(SectionLinks.MAX_DEPTH),
            MOST_WEIGHED,
            isClipped = true
        ).valueOrNull() ?: return emptyList()

        return (links.urls + links.rest)
            .filter {
                PageAddress.keyOf(address = it) !in known
            }.map {
                FoundSourcePage(
                    it,
                    links.aboutOf(it),
                    index.path
                )
            }
    }

    private suspend fun closest(question: String, candidates: List<FoundSourcePage>): List<FoundSourcePage> {
        val alike = scoresOf(textEmbedder, question, candidates.map { it.about })
        val scores = alike ?: candidates.map { shared(question, it.about) }

        val least = if (alike == null) 1.0 else LEAST_ALIKE
        val best = scores.maxOrNull() ?: return emptyList()
        if (best < least) return emptyList()

        return candidates
            .zip(scores)
            .filter { (_, score) ->
                score >= least && score >= best - NEAR_BEST
            }.sortedByDescending { it.second }
            .take(n = MOST)
            .map { it.first }
    }

    private fun shared(question: String, about: String): Double =
        (wordsOf(question) intersect wordsOf(about)).size.toDouble()

    private fun wordsOf(text: String): Set<String> = TextFolder.words(text, LEAST_LETTERS).toSet()

    companion object {
        const val MOST = 5
        private const val MOST_SECTIONS = 3
        private const val MOST_WEIGHED = 400
        private const val LEAST_ALIKE = 0.3
        private const val NEAR_BEST = 0.15
        private const val LEAST_LETTERS = 4
    }
}
