package app.notekea.feature.clips.domain.section

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.notes.domain.files.WebSourcesFolder
import app.notekea.feature.clips.domain.clip.WebClip
import app.notekea.feature.clips.domain.clip.WebClipNote

object WebClipSection {
    const val PAGES = WebSourcesFolder.PAGES_HEADING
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
            val name = uniqueName(WebClipNote.nameOf(clip.title), taken)

            val path = folder.child("$name${RelativePath.MARKDOWN_EXTENSION}")

            Triple(
                path,
                name,
                WebClipNote.textOf(clip, today)
            )
        }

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
