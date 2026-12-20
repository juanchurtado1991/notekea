package app.notekea.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.Test

/**
 * The Markdown grammar is written once, in core (`docs/code-review-2026-12-20.md`, X1–X3): headings, list items,
 * tasks, quotes, fences, wiki links and embeds in `core.domain.markdown` (`MarkdownSyntax`, `MarkdownPatterns`,
 * `FenceTracker`, `ListLine`, `TableRow`), the frontmatter's delimiter and keys in `core.notes.domain.frontmatter`. A
 * regex of that grammar anywhere else is a copy that will drift from it.
 */
class MarkdownGrammarTest : ArchitectureTestBase() {
    @Test
    fun `the Markdown grammar is written only in core's home for it`() {
        val grammar = GRAMMAR_SHAPES.map { Regex(pattern = it) }

        productionScope
            .files
            .filterNot { it.packagee?.name in HOMES }
            .filterNot { file -> WAITING_FOR_CHAT_REPLAY.any { file.path.endsWith(suffix = it) } }
            .assertFalse(
                additionalMessage = "docs/code-review-2026-12-20.md X1–X3: read lines with MarkdownSyntax, ListLine " +
                    "and FenceTracker, links with MarkdownPatterns, frontmatter with FrontmatterReader"
            ) { file ->
                grammar.any { it.containsMatchIn(input = file.text) }
            }
    }

    private companion object {
        val HOMES = setOf(
            "app.notekea.core.domain.markdown",
            "app.notekea.core.notes.domain.frontmatter"
        )

        /**
         * What a copy of the grammar looks like in source: a heading's `#{1,6}`, a list marker's `[-*+]` or `[.)]`, a
         * task's `[ xX]`, a fence's three backticks or tildes, a wiki link's escaped `[[`, a frontmatter's `---`.
         */
        val GRAMMAR_SHAPES = listOf(
            """#\{1,6\}""",
            """\[-\*\+\]""",
            """\[\.\)\]""",
            """\[ xX\]""",
            """`\{3,""",
            """~\{3,""",
            """\\\\\[\\\\\[""",
            """"---"""",
            """\\\\A---"""
        )

        /**
         * Copies that each reach what the chat sends its model (prompts, frames, note excerpts, the checks of its
         * changes), directly or through cards, clips, charts, suggestions, memory and the index. Their drift from the
         * one grammar is listed in `docs/code-review-2026-12-20.md` (X1–X3, left for a chat replay); one leaves this
         * list when it reads through core and a replay with `NOTEKEA_REPLAY_ONLY=1` asks the model nothing new.
         */
        val WAITING_FOR_CHAT_REPLAY = listOf(
        "cards/domain/CardFormat.kt",
        "cards/domain/OwnProperties.kt",
        "cards/domain/ParallelSections.kt",
        "cards/domain/StudiedText.kt",
        "cards/domain/WholeLines.kt",
        "charts/domain/ChartScript.kt",
        "chat/domain/actions/TaskMatch.kt",
        "chat/domain/finish/AnswerFacts.kt",
        "chat/domain/frame/EntryRivals.kt",
        "chat/domain/frame/FrameCandidates.kt",
        "chat/domain/frame/NoteEntries.kt",
        "chat/domain/frame/ToldEntries.kt",
        "chat/domain/prompt/OverviewPrompt.kt",
        "chat/domain/skill/BuiltInSkills.kt",
        "chat/domain/tools/change/AppendedAgain.kt",
        "chat/domain/tools/change/ChangeChecks.kt",
        "chat/domain/tools/change/ChartShown.kt",
        "chat/domain/tools/lookup/TopicNotes.kt",
        "chat/domain/writing/AttachedTexts.kt",
        "chat/domain/writing/CitedOnce.kt",
        "chat/domain/writing/ComposeNotesUseCase.kt",
        "chat/domain/writing/LineEdit.kt",
        "chat/domain/writing/ListedLine.kt",
        "chat/domain/writing/PageCited.kt",
        "chat/domain/writing/PageSources.kt",
        "chat/domain/writing/RewriteKept.kt",
        "chat/domain/writing/SiteLinks.kt",
        "clips/domain/MarkdownArticle.kt",
        "clips/domain/SupportCheck.kt",
        "clips/domain/WebSourceNote.kt",
        "core/domain/figures/WorkedFigures.kt",
        "core/memory/domain/MemoryCheck.kt",
        "core/memory/domain/MemoryLine.kt",
        "core/notes/domain/index/ChunkBlocks.kt",
        "core/notes/domain/MarkdownLineStripper.kt",
        "core/notes/domain/NewNoteDefaults.kt",
        "core/notes/domain/TextTagFinder.kt",
        "shell/data/chat/AppendedText.kt",
        "shell/data/chat/SuggestionsForChat.kt",
        "shell/data/chat/TaskInserted.kt",
        "shell/data/chat/UnderHeadings.kt",
        "shell/data/chat/VaultActionRunner.kt",
        "suggestions/domain/DatesComingFinder.kt"
        )
    }
}
