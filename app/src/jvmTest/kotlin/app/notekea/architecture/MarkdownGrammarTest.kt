package app.notekea.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Outside core's homes no regex holds a Markdown token, and no token is read by: given to kotlin.text's read API
 * ([TextReads.READ]), compared or set as a line's characters, values resolved and escapes decoded first. Writing
 * is free; a read of what is no Markdown is [KEPT_APART] (`docs/code-review-2026-12-20.md`, "Kept apart").
 */
class MarkdownGrammarTest : ArchitectureTestBase() {
    // Every production file's constants, so a value is known wherever it is set (`WebClipNote.ORIGINAL`).
    private val core = FileConstants.of(sources = productionScope.files.map { it.text })

    @Test
    fun `the Markdown grammar is written only in core's home for it`() {
        val copies = productionScope
            .files
            .filterNot {
                it.packagee?.name in FileConstants.HOMES
            }
            .flatMap { file ->
                GrammarCopies(source = file.text, core = core)
                    .copies()
                    .filterNot { copy ->
                        KEPT_APART.any { it.isOf(file = file.name, copy = copy) }
                    }
                    .map { "${file.path}:$it" }
            }

        assertEquals(
            expected = emptyList(),
            actual = copies,
            message = "docs/code-review-2026-12-20.md X1–X3: read lines with LineMarks, ListLine " +
                "and FenceTracker, blocks with MarkdownBlocks, links with MarkdownPatterns, formats with " +
                "InlineMarks, tables with TableRow, frontmatter with FrontmatterBlocks; a real difference " +
                "is a named parameter there"
        )
    }

    @Test
    fun `a copy is found in any spelling, and what is no Markdown is left alone`() {
        val found = GrammarSpellings.COPIES + GrammarSpellings.FLAGGED_BY_DESIGN
        val missed = found.filter { copiesOf(code = it).isEmpty() }
        assertEquals(expected = emptyList(), actual = missed)
        val flagged = GrammarSpellings.NOT_COPIES.filter { copiesOf(code = it).isNotEmpty() }
        assertEquals(expected = emptyList(), actual = flagged)
    }

    @Test
    fun `every exception is still needed`() {
        val unused = KEPT_APART.filterNot { kept ->
            productionScope
                .files
                .filter { it.name == kept.file }
                .flatMap { GrammarCopies(source = it.text, core = core).copies() }
                .any { kept.isOf(file = kept.file, copy = it) }
        }

        assertEquals(
            expected = emptyList(),
            actual = unused.map { it.toString() }
        )
    }

    private fun copiesOf(code: String): List<GrammarCopy> = GrammarCopies(
        source = "import app.notekea.core.domain.markdown.MarkdownSyntax.HEADING_MARK\n" +
            "fun f(l: String, t: String) {\n$code\n}",
        core = core
    ).copies()

    @Test
    fun `a separator kept apart hides only its own pipe`() {
        val listRead = GrammarCopy(
            line = 1,
            declaration = "checkedOf",
            matched = "- ",
            tokens = listOf("list")
        )

        val pipeRead = listRead.copy(matched = "|", tokens = listOf("|"))

        assertEquals(
            expected = listOf(false, true),
            actual = listOf(listRead, pipeRead).map { copy ->
                KEPT_APART.any { it.isOf(file = "TallyTool", copy = copy) }
            }
        )
    }

    /**
     * A file that reads by a token's character what is no Markdown, in one declaration of it, and why; with
     * [tokens], only reads of those tokens there are kept apart.
     */
    private class KeptApart(
        val file: String,
        val declaration: String,
        val why: String,
        val tokens: List<String>? = null
    ) {
        fun isOf(file: String, copy: GrammarCopy): Boolean =
            file == this.file &&
                copy.declaration == declaration &&
                (tokens == null || copy.tokens == tokens)

        override fun toString(): String = "$file.$declaration ($why)"
    }

    private companion object {
        /** Listed under "Kept apart" in `docs/code-review-2026-12-20.md` too. */
        val KEPT_APART = listOf(
            KeptApart(
                file = "CanvasColors",
                declaration = "of",
                why = "a canvas color is written \"#rrggbb\""
            ),
            KeptApart(
                file = "WebHost",
                declaration = "of",
                why = "a web address's fragment ends its host"
            ),
            KeptApart(
                file = "FetchTool",
                declaration = "allowedOf",
                why = "a web address's query and fragment marks"
            ),
            KeptApart(
                file = "ValidateFileNameUseCase",
                declaration = "invoke",
                why = "the characters a file's name cannot hold"
            ),
            KeptApart(
                file = "FindSectionUseCase",
                declaration = "NOT_TEXT",
                why = "HTML elements that hold no article text"
            ),
            KeptApart(file = "FindSectionUseCase", declaration = "TAG", why = "an HTML tag"),
            KeptApart(
                file = "FindSectionUseCase",
                declaration = "SITEMAP_INDEX",
                why = "an XML sitemap's entry"
            ),
            KeptApart(file = "PageVideos", declaration = "IFRAME", why = "an HTML iframe"),
            KeptApart(
                file = "PageVideos",
                declaration = "LITE",
                why = "an HTML lite-youtube element"
            ),
            KeptApart(file = "SectionRanker", declaration = "TITLE", why = "an HTML page's title"),
            KeptApart(
                file = "HtmlMarkdown",
                declaration = "headingOf",
                why = "a web page heading's permalink mark"
            ),
            KeptApart(
                file = "WholeLines",
                declaration = "BREAK_TAG",
                why = "an HTML line break, <br>"
            ),
            KeptApart(
                file = "OverviewPrompt",
                declaration = "DROPPED",
                why = "HTML tags and Templater's <% %> dropped from the overview"
            ),
            KeptApart(
                file = "JsonFence",
                declaration = "opened",
                why = "the model's channel tags, <|channel> and <channel|>"
            ),
            KeptApart(
                file = "PortalColorSchemeParser",
                declaration = "VALUE",
                why = "a D-Bus reply, <uint32 n>"
            ),
            KeptApart(
                file = "YouTubeLinks",
                declaration = "WATCH",
                why = "a YouTube address's query and fragment"
            ),
            KeptApart(
                file = "YouTubeLinks",
                declaration = "PATH",
                why = "a YouTube address's query and fragment"
            ),
            KeptApart(
                file = "YouTubeLinks",
                declaration = "SHORT_PATH",
                why = "a YouTube address's query and fragment"
            ),
            KeptApart(
                file = "SectionLinks",
                declaration = "BROKEN",
                why = "the characters a web address cannot hold"
            ),
            KeptApart(
                file = "JGitExclude",
                declaration = "SPECIAL",
                why = "a gitignore pattern's special characters"
            ),
            KeptApart(
                file = "HtmlMarkdown",
                declaration = "LANGUAGE",
                why = "an HTML code element's language class, c# too"
            ),
            KeptApart(
                file = "PageCited",
                declaration = "EMOJI_FORM",
                why = "an emoji's keycap, whose bases are a digit, # and *"
            ),
            KeptApart(
                file = "CommandSystemMotion",
                declaration = "isReduced",
                why = "a gsettings reply, <false>"
            ),
            // The twenty-second review: a value's own pipe is kept apart by name, not trusted by a rule.
            KeptApart(
                file = "Suggestion",
                declaration = "dateOf",
                why = "a suggestion's id, its fields joined by the id's own separator",
                tokens = listOf("|")
            ),
            KeptApart(
                file = "SettingsSuggestionMarksStore",
                declaration = "snoozeOf",
                why = "a stored snooze, its fields joined by the store's own separator",
                tokens = listOf("|")
            ),
            KeptApart(
                file = "TallyTool",
                declaration = "checkedOf",
                why = "a tally item, its figure and its words joined by the tool's own separator",
                tokens = listOf("|")
            )
        )
    }
}
