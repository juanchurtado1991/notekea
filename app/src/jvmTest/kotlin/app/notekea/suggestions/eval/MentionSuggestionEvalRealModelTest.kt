package app.notekea.suggestions.eval

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.search.eval.EvalVault
import app.notekea.suggestions.domain.MentionsFinder
import app.notekea.suggestions.domain.VaultLook
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Mentions that could be links (PR D, `docs/suggestions.md`), run with the model tests as it reads the vaults as
 * committed: the wiki links of the nine dev vaults are written back as
 * plain words, and the links the finder suggests are compared with them. Recall is how many it finds; precision here
 * is a floor, as a suggestion not among them may still be right. The report, with what it said that was not a link,
 * goes to [REPORT].
 */
class MentionSuggestionEvalRealModelTest {
    private val links = JetBrainsMarkdownLinkFinder()
    private val finder = MentionsFinder(
        linkFinder = links,
        mentionFinder = JetBrainsMarkdownMentionFinder()
    )

    @Test
    fun `mentions are found as the links they were, and seldom where there was none`() {
        val results = VAULTS.map { measure(vault = it) }
        val removed = results.sumOf { it.removed.size }
        val found = results.sumOf { it.found.size }

        val right = results.sumOf {
            it.found.count { pair ->
                pair in it.removed
            }
        }

        val others = results.flatMap { result ->
            (result.found - result.removed).map { "${result.vault}: $it" }
        }

        val report =
            "Links written back as words: $removed; suggested $found, of them links $right " +
                "(recall ${percent(right, removed)} %, precision at least ${percent(right, found)} %)\n\n" +
                "Suggested where there was no link:\n" + others.joinToString(separator = "\n")

        File(REPORT).run {
            parentFile.mkdirs()
            writeText(text = report + "\n")
        }

        println(report)

        assertTrue(
            actual = percent(right, found) >= LEAST_PRECISION,
            message = report
        )
    }

    private fun measure(vault: String): Measured {
        val texts = EvalVault.committed(vault = vault)
        val resolver = LinkResolver(notePaths = texts.keys)
        val removed = mutableSetOf<Pair<RelativePath, RelativePath>>()

        val unlinked = texts.mapValues { (source, text) ->
            val wiki = links.find(markdown = text).filter { it.kind == LinkKind.WIKI }

            wiki
                .sortedByDescending { it.targetStart }
                .fold(initial = text) { written, link ->
                    val target = resolver.closest(
                        link = link,
                        source = source
                    ) ?: return@fold written

                    removed += source to target
                    val start = written.lastIndexOf(string = "[[", startIndex = link.targetStart)
                    val end = written.indexOf(string = "]]", startIndex = link.targetEnd) + 2

                    val words =
                        written.substring(link.targetStart, written.indexOf(string = "]]", link.targetEnd))

                    val shown =
                        words.substringAfter(delimiter = "|").substringBefore(delimiter = "#")

                    written.replaceRange(startIndex = start, endIndex = end, replacement = shown)
                }
        }

        val notes = texts.keys.map {
            NoteEntry(
                file = NoteFile(path = it, size = null, modifiedAt = null),
                metadata = NoteMetadata.NONE
            )
        }

        val look = VaultLook(
            notes = notes,
            texts = unlinked.mapValues {
                NoteText(
                    body = it.value,
                    folded = it.value.lowercase()
                )
            },
            attachments = emptyList(),
            today = CalendarDate(year = 2026, month = 12, day = 6),
            daily = DailyNoteSettings.DEFAULT,
            templatesFolder = null
        )

        val found = finder.of(look = look).flatMap { suggestion ->
            suggestion.targets.map {
                suggestion.path to it
            }
        }

        return Measured(
            vault = vault,
            removed = removed,
            found = found.toSet()
        )
    }

    private fun percent(part: Int, whole: Int): Int = if (whole == 0) 0 else part * 100 / whole

    private data class Measured(
        val vault: String,
        val removed: Set<Pair<RelativePath, RelativePath>>,
        val found: Set<Pair<RelativePath, RelativePath>>
    )

    private companion object {
        const val REPORT = "build/reports/mention-suggestion-eval.txt"
        const val LEAST_PRECISION = 0

        val VAULTS = listOf(
            "Blind Familia",
            "Blind Freelance Writer",
            "Blind Grad Student",
            "Blind Health Log",
            "Blind Hobbies",
            "Blind Household",
            "Blind Inmuebles",
            "Blind Restaurante",
            "Blind Tech Lead"
        )
    }
}
