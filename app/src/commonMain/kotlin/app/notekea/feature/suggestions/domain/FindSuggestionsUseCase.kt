package app.notekea.feature.suggestions.domain

import app.notekea.core.notes.domain.links.LinkFinder
import app.notekea.core.notes.domain.mentions.MentionFinder
import app.notekea.core.suggestions.domain.SuggestionKind
import app.notekea.feature.suggestions.domain.finders.BrokenLinksFinder
import app.notekea.feature.suggestions.domain.finders.DatesComingFinder
import app.notekea.feature.suggestions.domain.finders.DuplicatesFinder
import app.notekea.feature.suggestions.domain.finders.MentionsFinder
import app.notekea.feature.suggestions.domain.finders.NoCardsFinder
import app.notekea.feature.suggestions.domain.finders.TasksLeftFinder

class FindSuggestionsUseCase(linkFinder: LinkFinder, mentionFinder: MentionFinder) {
    private val tasksLeft = TasksLeftFinder()
    private val datesComing = DatesComingFinder()
    private val brokenLinks = BrokenLinksFinder(linkFinder)
    private val duplicates = DuplicatesFinder()
    private val noCards = NoCardsFinder()
    private val mentions = MentionsFinder(linkFinder, mentionFinder)

    operator fun invoke(look: VaultLook, kinds: Set<SuggestionKind>): List<Suggestion> =
        kinds.sorted().flatMap { kind ->
            when (kind) {
                SuggestionKind.TASKS_LEFT -> tasksLeft.of(look).sortedByDescending { it.date }
                SuggestionKind.DATES_COMING -> datesComing.of(look = look).sortedBy { it.date }
                SuggestionKind.BROKEN_LINKS -> brokenLinks.of(look).sortedBy { it.path.value }
                SuggestionKind.DUPLICATES -> duplicates.of(look = look).sortedBy { it.path.value }
                SuggestionKind.MENTIONS -> mentions.of(look = look).sortedBy { it.path.value }
                SuggestionKind.CARDS -> noCards.of(look = look).sortedBy { it.path.value }
                SuggestionKind.FOLDERS, SuggestionKind.CONTRADICTIONS -> emptyList()
            }
        }
}
