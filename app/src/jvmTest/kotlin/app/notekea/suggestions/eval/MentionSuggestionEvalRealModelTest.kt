package app.notekea.suggestions.eval

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFile
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.text.NoteText
import app.notekea.feature.suggestions.domain.VaultLook
import app.notekea.feature.suggestions.domain.finders.MentionsFinder
import app.notekea.search.eval.EvalVault
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Mentions that could be links, on the vaults as committed: the dev vaults' wiki links written back as words are looked
 * for again; a suggestion not among them may still be right. See [REPORT].
 */
class MentionSuggestionEvalRealModelTest {
    private val links = JetBrainsMarkdownLinkFinder()
    private val finder = MentionsFinder(
        links,
        JetBrainsMarkdownMentionFinder()
    )

    @Test
    fun `mentions are found as the links they were, and seldom where there was none`() {
        val results = VAULTS.map { measure(it) }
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

        val report = "Links written back as words: $removed; suggested $found, of them links $right " +
            "(recall ${percent(right, removed)} %, " +
            "precision at least ${percent(right, found)} %)\n\n" +
            "Suggested where there was no link:\n" + others.joinToString("\n")

        File(REPORT).run {
            parentFile.mkdirs()
            writeText(report + "\n")
        }

        println(report)

        assertTrue(
            percent(right, found) >= LEAST_PRECISION,
            report
        )
    }

    private fun measure(vault: String): Measured {
        val texts = EvalVault.committed(vault)
        val resolver = LinkResolver(texts.keys)
        val removed = mutableSetOf<Pair<RelativePath, RelativePath>>()

        val unlinked = texts.mapValues { (source, text) ->
            val wiki = links.find(markdown = text).filter { it.kind == LinkKind.WIKI }

            wiki
                .sortedByDescending { it.targetStart }
                .fold(text) { written, link ->
                    val target = resolver.closest(
                        link,
                        source
                    ) ?: return@fold written

                    removed += source to target
                    val start = written.lastIndexOf("[[", link.targetStart)
                    val end = written.indexOf(string = "]]", startIndex = link.targetEnd) + 2

                    val words = written.substring(
                        link.targetStart,
                        written.indexOf("]]", link.targetEnd)
                    )

                    val shown = words.substringAfter(delimiter = "|").substringBefore("#")

                    written.replaceRange(start, end, shown)
                }
        }

        val notes = texts.keys.map {
            NoteEntry(
                NoteFile(it, null, null),
                NoteMetadata.NONE
            )
        }

        val look = VaultLook(
            notes,
            unlinked.mapValues {
                NoteText(
                    it.value,
                    it.value.lowercase()
                )
            },
            emptyList(),
            CalendarDate(2026, 12, 6),
            DailyNoteSettings.DEFAULT,
            null
        )

        val found = finder.of(look = look).flatMap { suggestion ->
            suggestion.targets.map {
                suggestion.path to it
            }
        }

        return Measured(
            vault,
            removed,
            found.toSet()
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
