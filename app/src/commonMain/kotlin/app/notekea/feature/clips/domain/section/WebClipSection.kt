package app.notekea.feature.clips.domain.section

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.notes.domain.files.WebSourcesFolder
import app.notekea.feature.clips.domain.clip.WebClip
import app.notekea.feature.clips.domain.clip.WebClipNote

object WebClipSection {
    const val PAGES = WebSourcesFolder.PAGES_HEADING
    private const val PURPOSE_MARK = ": "
    private const val SKIPPED = "Not clipped (no article found):"

    private val SITE_SUFFIX = Regex("\\s[-|–—]\\s[^-|–—]+$")

    fun withoutSiteName(clips: List<WebClip>): List<WebClip> {
        val suffix = SITE_SUFFIX
            .find(clips.firstOrNull()?.title.orEmpty())
            ?.value
            ?.takeIf { suffix ->
                clips.drop(1).any { it.title.endsWith(suffix) }
            } ?: return clips

        return clips.map { it.copy(title = it.title.removeSuffix(suffix)) }
    }

    /** The index and its pages, for who writes all of them or none. */
    fun notesOf(done: SectionStep.Done, today: String, levels: Int = 1): List<Pair<RelativePath, String>> {
        val index = WebClipNote.FOLDER.child(WebClipNote.nameOf(done.main.title) + RelativePath.MARKDOWN_EXTENSION)
        val pages = pagesOf(done, index, today)

        return listOf(index to indexOf(done, pages, today, levels)) + pages.map { it.path to it.text }
    }

    /** Each page's note, in a folder named after the index. */
    fun pagesOf(done: SectionStep.Done, index: RelativePath, today: String): List<SectionPage> {
        val folder = folderOf(index)
        val taken = mutableSetOf<String>()

        return done.pages.map { clip ->
            val name = uniqueName(WebClipNote.nameOf(clip.title), taken)
            val path = folder.child("$name${RelativePath.MARKDOWN_EXTENSION}")
            SectionPage(clip.url, path, WebClipNote.textOf(clip, today))
        }
    }

    /** The index lists [written] only: a page listed with no note would read as one the person deleted. */
    fun indexOf(
        done: SectionStep.Done,
        written: List<SectionPage>,
        today: String,
        levels: Int
    ): String {
        val listed = buildString {
            append(PAGES).append("\n\n")
            done.summary?.let { append(it.trim()).append("\n\n") }

            written.forEach { page ->
                append(ListedPage(page.path.folder.name, page.path.nameWithoutExtension, page.url).line)
                purposeOf(done.about[page.url])?.let { append(" — ").append(it) }
                append('\n')
            }

            if (done.skipped.isNotEmpty()) {
                append("\n").append(SKIPPED).append("\n\n")
                done.skipped.forEach { append("- ").append(it).append('\n') }
            }
        }

        return WebClipNote.textOf(
            done.main,
            today,
            listed,
            levels
        )
    }

    fun folderOf(index: RelativePath): RelativePath = index.folder.child(index.nameWithoutExtension.lowercase())

    private fun purposeOf(about: String?): String? = about?.substringAfter(PURPOSE_MARK, "")?.ifEmpty { null }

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
