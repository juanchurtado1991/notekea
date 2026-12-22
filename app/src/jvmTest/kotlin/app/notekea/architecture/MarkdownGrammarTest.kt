package app.notekea.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Outside core's homes no regex holds a Markdown token, and no token is read by: given to kotlin.text's read API
 * ([TextReads.READ]), compared or set as a line's characters, values resolved and escapes decoded first. Writing
 * is free; a read of what is no Markdown is [KEPT_APART], each with why it is no Markdown.
 */
class MarkdownGrammarTest : ArchitectureTestBase() {
    // Every production file's constants, so a value is known wherever it is set (`WebClipNote.ORIGINAL`).
    private val core = FileConstants.of(productionScope.files.map { it.text })

    @Test
    fun `the Markdown grammar is written only in core's home for it`() {
        val copies = productionScope
            .files
            .filterNot {
                it.packagee?.name in FileConstants.HOMES
            }.flatMap { file ->
                GrammarCopies(source = file.text, core = core)
                    .copies()
                    .filterNot { copy ->
                        KEPT_APART.any { it.isOf(file.name, copy) }
                    }.map { "${file.path}:$it" }
            }

        assertEquals(
            emptyList(),
            copies,
            "Read lines with LineMarks, ListLine " +
                "and FenceTracker, blocks with MarkdownBlocks, links with MarkdownPatterns, formats with " +
                "InlineMarks, tables with TableRow, frontmatter with FrontmatterBlocks; a real difference " +
                "is a named parameter there"
        )
    }

    @Test
    fun `a copy is found in any spelling, and what is no Markdown is left alone`() {
        val found = GrammarSpellings.COPIES + GrammarSpellings.FLAGGED_BY_DESIGN
        val missed = found.filter { copiesOf(it).isEmpty() }
        assertEquals(emptyList(), missed)
        val flagged = GrammarSpellings.NOT_COPIES.filter { copiesOf(it).isNotEmpty() }
        assertEquals(emptyList(), flagged)
    }

    @Test
    fun `every exception is still needed`() {
        val unused = KEPT_APART.filterNot { kept ->
            productionScope
                .files
                .filter { it.name == kept.file }
                .flatMap { GrammarCopies(it.text, core).copies() }
                .any { kept.isOf(kept.file, it) }
        }

        assertEquals(
            emptyList(),
            unused.map { it.toString() }
        )
    }

    private fun copiesOf(code: String): List<GrammarCopy> = GrammarCopies(
        "import app.notekea.core.domain.markdown.MarkdownSyntax.HEADING_MARK\n" +
            "fun f(l: String, t: String) {\n$code\n}",
        core
    ).copies()

    @Test
    fun `a separator kept apart hides only its own pipe`() {
        val listRead = GrammarCopy(
            1,
            "checkedOf",
            "- ",
            listOf("list")
        )

        val pipeRead = listRead.copy(matched = "|", tokens = listOf("|"))

        assertEquals(
            listOf(false, true),
            listOf(listRead, pipeRead).map { copy ->
                KEPT_APART.any { it.isOf("TallyTool", copy) }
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
        val KEPT_APART = listOf(
            KeptApart(
                "CanvasColors",
                "of",
                "a canvas color is written \"#rrggbb\""
            ),
            KeptApart(
                "WebHost",
                "of",
                "a web address's fragment ends its host"
            ),
            KeptApart(
                "FetchTool",
                "allowedOf",
                "a web address's query and fragment marks"
            ),
            KeptApart(
                "ValidateFileNameUseCase",
                "invoke",
                "the characters a file's name cannot hold"
            ),
            KeptApart(
                "FindSectionUseCase",
                "NOT_TEXT",
                "HTML elements that hold no article text"
            ),
            KeptApart("FindSectionUseCase", "TAG", "an HTML tag"),
            KeptApart(
                "FindSectionUseCase",
                "SITEMAP_INDEX",
                "an XML sitemap's entry"
            ),
            KeptApart("PageVideos", "IFRAME", "an HTML iframe"),
            KeptApart(
                "PageVideos",
                "LITE",
                "an HTML lite-youtube element"
            ),
            KeptApart("SectionRanker", "TITLE", "an HTML page's title"),
            KeptApart(
                "HtmlMarkdown",
                "headingOf",
                "a web page heading's permalink mark"
            ),
            KeptApart(
                "WholeLines",
                "BREAK_TAG",
                "an HTML line break, <br>"
            ),
            KeptApart(
                "OverviewPrompt",
                "DROPPED",
                "HTML tags and Templater's <% %> dropped from the overview"
            ),
            KeptApart(
                "JsonFence",
                "opened",
                "the model's channel tags, <|channel> and <channel|>"
            ),
            KeptApart(
                "PortalColorSchemeParser",
                "VALUE",
                "a D-Bus reply, <uint32 n>"
            ),
            KeptApart(
                "YouTubeLinks",
                "WATCH",
                "a YouTube address's query and fragment"
            ),
            KeptApart(
                "YouTubeLinks",
                "PATH",
                "a YouTube address's query and fragment"
            ),
            KeptApart(
                "YouTubeLinks",
                "SHORT_PATH",
                "a YouTube address's query and fragment"
            ),
            KeptApart(
                "SectionLinks",
                "BROKEN",
                "the characters a web address cannot hold"
            ),
            KeptApart(
                "JGitExclude",
                "SPECIAL",
                "a gitignore pattern's special characters"
            ),
            KeptApart(
                "JGitExclude",
                "MARKED",
                "a gitignore comment's mark"
            ),
            KeptApart(
                "HtmlMarkdown",
                "LANGUAGE",
                "an HTML code element's language class, c# too"
            ),
            KeptApart(
                "PageCited",
                "EMOJI_FORM",
                "an emoji's keycap, whose bases are a digit, # and *"
            ),
            KeptApart("PageCited", "RUN_WORD", "the signs a name ends with, C# or C++"),
            KeptApart(
                "CommandSystemMotion",
                "isReduced",
                "a gsettings reply, <false>"
            ),
            // The twenty-second review: a value's own pipe is kept apart by name, not trusted by a rule.
            KeptApart(
                "Suggestion",
                "dateOf",
                "a suggestion's id, its fields joined by the id's own separator",
                listOf("|")
            ),
            KeptApart(
                "SettingsSuggestionMarksStore",
                "snoozeOf",
                "a stored snooze, its fields joined by the store's own separator",
                listOf("|")
            ),
            KeptApart(
                "TallyTool",
                "checkedOf",
                "a tally item, its figure and its words joined by the tool's own separator",
                listOf("|")
            )
        )
    }
}
