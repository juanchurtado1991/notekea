package app.notekea.clips.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.notes.domain.nameKeyOf

/**
 * A clipped section as the notes it becomes: the page itself at `Web sources/<title>.md` with a "## Pages" list linking
 * each linked page, and those in `Web sources/<title>/`, one note each, under names no two share.
 */
object WebClipSection {
    const val PAGES = WebSourcesFolder.PAGES_HEADING
    private const val SKIPPED = "Not clipped (no article found):"

    // Three pages at least, a paragraph on three in five of them is the site's, not the page's.
    private const val MIN_SHARED = 3
    private const val MENU_WORDS = 4
    private const val MENU_RUN = 8
    private const val SHARED_SHARE = 3
    private const val SHARED_SHARE_DIVISOR = 5
    private val SITE_SUFFIX = Regex("\\s[-|–—]\\s[^-|–—]+$")

    /** Whether a section of [pages] pages, its index included, is enough to tell the site's repeated text apart. */
    fun isCleanable(pages: Int): Boolean = pages >= MIN_SHARED

    /**
     * A section's [clips], its index first, without what every page repeats (the site's menu, read as text on some
     * sites) and without the site's name after each title ("Axiom - traceloop").
     */
    fun cleaned(clips: List<WebClip>): List<WebClip> {
        if (!isCleanable(clips.size)) return clips

        val shared = clips
            .flatMap { it.article.paragraphs.distinct() }
            .groupingBy { it }
            .eachCount()
            .filterValues {
                it * SHARED_SHARE_DIVISOR >= clips.size * SHARED_SHARE
            }.keys

        val suffix = SITE_SUFFIX
            .find(clips.first().title)
            ?.value
            ?.takeIf { suffix ->
                clips.drop(1).any { it.title.endsWith(suffix) }
            }.orEmpty()

        return clips.map { clip ->
            val article = clip.article
            val own = withoutMenus(article.paragraphs.filterNot { it in shared })

            clip.copy(
                title = clip.title.removeSuffix(suffix),
                article = article.copy(paragraphs = own.ifEmpty { article.paragraphs })
            )
        }
    }

    // A run of many lines of a few words each is a menu read as text ("Community", "Support", "Start now", …).
    private fun withoutMenus(paragraphs: List<String>): List<String> {
        val isShort = paragraphs.map {
            it.split(' ').size <= MENU_WORDS
        }

        val kept = mutableListOf<String>()
        var start = 0

        while (start < paragraphs.size) {
            var end = start
            while (isSameRun(isShort, start, end)) end++
            val isMenu = isShort[start] && end - start >= MENU_RUN
            if (!isMenu) kept += paragraphs.subList(start, end)
            start = end
        }

        return kept
    }

    private fun isSameRun(
        isShort: List<Boolean>,
        start: Int,
        end: Int
    ): Boolean = end < isShort.size && isShort[end] == isShort[start]

    /**
     * Each note's path and text; [today] is the date they were clipped (YYYY-MM-DD). The index and the folder of its
     * pages are named [name], in [sources].
     */
    fun notesOf(
        done: SectionStep.Done,
        today: String,
        levels: Int = 1,
        name: String = WebClipNote.nameOf(done.main.title),
        sources: RelativePath = WebClipNote.FOLDER
    ): List<Pair<RelativePath, String>> {
        val folder = sources.child(name.lowercase())
        val taken = mutableSetOf<String>()

        val pages = done.pages.map { clip ->
            val name = uniqueName(
                WebClipNote.nameOf(clip.title),
                taken
            )

            val path = folder.child("$name${RelativePath.MARKDOWN_EXTENSION}")

            Triple(
                path,
                name,
                WebClipNote.textOf(clip, today)
            )
        }

        // What each page is for, as the site's llms.txt says it: "Axiom: Send traces to Axiom" after its link.
        val purposes = done.pages.map { clip ->
            done
                .about[clip.url]
                ?.takeIf {
                    ": " in it
                }?.substringAfter(delimiter = ": ")
        }

        val listed = buildString {
            append(PAGES).append("\n\n")
            done.summary?.let { append(it.trim()).append("\n\n") }

            pages.forEachIndexed { index, (_, name, _) ->
                // Linked by the folder as it is made, in lowercase: "Intro" is in "intro".
                append("- [[${folder.name}/$name|$name]]")
                purposes[index]?.let { append(" — ").append(it) }
                append('\n')
            }

            if (done.skipped.isNotEmpty()) {
                append("\n").append(SKIPPED).append("\n\n")
                done.skipped.forEach { append("- ").append(it).append('\n') }
            }
        }

        val index = WebClipNote.textOf(
            done.main,
            today,
            listed,
            levels
        )

        val main = sources.child(name = name + RelativePath.MARKDOWN_EXTENSION) to index

        return listOf(main) + pages.map { (path, _, text) ->
            path to text
        }
    }

    // "Axiom", then "Axiom 2" when two pages have one title.
    internal fun uniqueName(wanted: String, taken: MutableSet<String>): String {
        var name = wanted
        var number = 1

        while (!taken.add(nameKeyOf(name))) {
            number++
            name = "$wanted $number"
        }

        return name
    }
}
