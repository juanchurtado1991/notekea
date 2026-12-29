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

    private val SITE_SUFFIX = Regex("\\s[-|–—]\\s[^-|–—]+$")

    /** A section's [clips], its index first, without the site's name after each title ("Axiom - traceloop"). */
    fun withoutSiteName(clips: List<WebClip>): List<WebClip> {
        val suffix = SITE_SUFFIX
            .find(clips.firstOrNull()?.title.orEmpty())
            ?.value
            ?.takeIf { suffix ->
                clips.drop(1).any { it.title.endsWith(suffix) }
            } ?: return clips

        return clips.map { it.copy(title = it.title.removeSuffix(suffix)) }
    }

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
                append(ListedPage(folder.name, name, done.pages[index].url).line)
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
