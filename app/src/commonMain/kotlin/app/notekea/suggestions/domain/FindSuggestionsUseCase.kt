package app.notekea.suggestions.domain

import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.mentions.MentionFinder
import app.notekea.core.suggestions.domain.SuggestionKind

/**
 * What the code is sure to find in the person's notes, of the [kinds] turned on, by the code alone: open tasks left
 * last week, dates coming, links to missing notes, notes almost the same, names written without a link and notes with
 * no cards (`docs/suggestions.md`); what the model is asked comes apart, asked by the person. The kinds in order.
 */
class FindSuggestionsUseCase(
    linkFinder: LinkFinder,
    mentionFinder: MentionFinder
) {
    private val tasksLeft = TasksLeftFinder()
    private val datesComing = DatesComingFinder()
    private val brokenLinks = BrokenLinksFinder(linkFinder = linkFinder)
    private val duplicates = DuplicatesFinder()
    private val noCards = NoCardsFinder()
    private val mentions = MentionsFinder(linkFinder = linkFinder, mentionFinder = mentionFinder)

    operator fun invoke(look: VaultLook, kinds: Set<SuggestionKind>): List<Suggestion> =
        kinds.sorted().flatMap { kind ->
            when (kind) {
                SuggestionKind.TASKS_LEFT -> tasksLeft.of(look).sortedByDescending { it.date }

                SuggestionKind.DATES_COMING -> datesComing.of(look = look).sortedBy { it.date }

                SuggestionKind.BROKEN_LINKS -> brokenLinks.of(look).sortedBy { it.path.value }

                SuggestionKind.DUPLICATES -> duplicates.of(look = look).sortedBy { it.path.value }

                SuggestionKind.MENTIONS -> mentions.of(look = look).sortedBy { it.path.value }

                SuggestionKind.CARDS -> noCards.of(look = look).sortedBy { it.path.value }

                // Asked of the model, apart, a few at a time.
                SuggestionKind.FOLDERS, SuggestionKind.CONTRADICTIONS -> emptyList()
            }
        }
}
