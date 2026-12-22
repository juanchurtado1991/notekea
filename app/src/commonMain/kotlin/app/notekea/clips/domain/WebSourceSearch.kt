package app.notekea.clips.domain

import app.notekea.core.embedding.domain.TextEmbedder
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.web.domain.WebHost

/**
 * When the notes lack an answer: the unclipped pages of the vault's web source sites closest to the question, and those
 * the person picks clipped into their sections. Never the web at large.
 */
class WebSourceSearch(
    private val notes: WebSourceNotes,
    private val findSection: FindSectionUseCase,
    private val textEmbedder: TextEmbedder
) {
    /** The sites ("wordpress.org") the vault has sections of web sources of. */
    suspend fun sites(vaultPath: String): List<String> = sectionsOf(vaultPath = vaultPath)
        .mapNotNull { it.index?.source }
        .map { WebHost.of(it) }
        .distinct()

    /** At most [MOST] pages not clipped yet, the closest to [question] first; [onFound] told how many it weighs. */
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

        return closest(
            question,
            candidates.distinctBy { PageAddress.keyOf(it.url) }
        )
    }

    /** [pages] clipped into their sections, without the model, each told to [onPage] first; the notes written. */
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

                UpdatedSection(section, notes, vaultPath, today).add(
                    chosen.map { it.url },
                    onPage
                )
            }
    }

    // The sections clipped with their pages, the largest first: a page clipped alone has no site to look in.
    private suspend fun sectionsOf(vaultPath: String): List<SourceSection> = notes
        .sectionsOf(vaultPath = vaultPath, target = WebSourcesFolder.PATH)
        .filter { section ->
            val index = section.index
            index != null && (section.notes.size > 1 || WebSourceNote.hasPages(index.text))
        }.sortedByDescending { it.notes.size }

    // The pages the section's site has now, a level past what was clipped, that no note came from.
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

    // By meaning, with the model the notes are searched with; by the words they share when it cannot say. Only
    // pages close to the best one: a page that merely exists answers nothing.
    private suspend fun closest(
        question: String,
        candidates: List<FoundSourcePage>
    ): List<FoundSourcePage> {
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
