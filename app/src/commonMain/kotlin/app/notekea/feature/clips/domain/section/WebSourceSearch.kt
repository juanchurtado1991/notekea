package app.notekea.feature.clips.domain.section

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.core.notes.domain.files.WebSourcesFolder
import app.notekea.core.web.domain.PageProblem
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
    ): Outcome<List<FoundSourcePage>, PageProblem> {
        val candidates = mutableListOf<FoundSourcePage>()
        val problems = mutableListOf<PageProblem>()

        sectionsOf(vaultPath = vaultPath).take(n = MOST_SECTIONS).forEach { section ->
            when (val read = unclipped(section)) {
                is Outcome.Success -> candidates += read.value
                is Outcome.Failure -> problems += read.error
            }

            onFound(candidates.size)
        }

        val found = closest(question, candidates.distinctBy { PageAddress.keyOf(it.url) })
        val problem = problems.firstOrNull().takeIf { found.isEmpty() }

        return problem?.let { Outcome.Failure(it) } ?: Outcome.Success(found)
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

    private suspend fun unclipped(section: SourceSection): Outcome<List<FoundSourcePage>, PageProblem> {
        val index = section.index ?: return Outcome.Success(emptyList())

        val known = section.notes.map { PageAddress.keyOf(it.source) }.toSet()

        val levels = WebSourceNote.levelsOf(text = index.text) + 1

        return findSection(
            index.source,
            levels.coerceAtMost(SectionLinks.MAX_DEPTH),
            MOST_WEIGHED,
            isClipped = true
        ).map { links ->
            (links.urls + links.rest)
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
    }

    private suspend fun closest(question: String, candidates: List<FoundSourcePage>): List<FoundSourcePage> {
        if (candidates.isEmpty()) return emptyList()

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
