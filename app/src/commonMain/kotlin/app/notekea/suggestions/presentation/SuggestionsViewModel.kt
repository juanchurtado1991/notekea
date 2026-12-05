package app.notekea.suggestions.presentation

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.suggestions.domain.SuggestionPreferences
import app.notekea.core.suggestions.domain.SuggestionPreferencesStore
import app.notekea.suggestions.domain.FindSuggestionsUseCase
import app.notekea.suggestions.domain.MoveTasksToTodayUseCase
import app.notekea.suggestions.domain.NextTip
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.SuggestionMarks
import app.notekea.suggestions.domain.SuggestionMarksStore
import app.notekea.suggestions.domain.Tip
import app.notekea.suggestions.domain.VaultLook
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.time.Clock

/**
 * The Suggestions tab of a vault (`docs/suggestions.md`): what the code finds in the notes, looked for again a moment
 * after they change, less what the person dismissed or put off; and the tip of the day, learnt as soon as the person
 * does what it teaches ([steps], the app's trail).
 */
class SuggestionsViewModel(
    private val vaultPath: String,
    private val findSuggestions: FindSuggestionsUseCase,
    private val moveTasksToToday: MoveTasksToTodayUseCase,
    private val marksStore: SuggestionMarksStore,
    private val preferencesStore: SuggestionPreferencesStore,
    private val noteTextCache: NoteTextCache,
    private val vaultSettingsReader: VaultSettingsReader,
    private val clock: Clock,
    private val localCalendar: LocalCalendar,
    private val dispatchers: AppDispatchers,
    steps: Flow<String>
) : BaseViewModel<SuggestionsState, SuggestionsIntent, SuggestionsEffect>(
    initialState = SuggestionsState()
) {
    private var preferences = SuggestionPreferences()
    private var marks: SuggestionMarks? = null
    private var found: List<Suggestion> = emptyList()
    private var isShown = false
    private var hasLooked = false
    private var looking: Job? = null
    private var notes: Collection<NoteEntry> = emptyList()
    private var attachments: Collection<RelativePath> = emptyList()

    init {
        launchLogged(message = PREFERENCES_FAILED) {
            preferencesStore.observe().collect { preferencesChanged(changed = it) }
        }

        launchLogged(message = PREFERENCES_FAILED) {
            steps.collect { learn(step = it) }
        }
    }

    override fun handleIntent(intent: SuggestionsIntent) {
        when (intent) {
            is SuggestionsIntent.OnVaultChange -> {
                vaultChanged(intent = intent)
            }

            is SuggestionsIntent.OnShownChange -> {
                shownChanged(isNowShown = intent.isShown)
            }

            is SuggestionsIntent.OnAct -> {
                suggestionOf(id = intent.id)?.let { act(suggestion = it) }
            }

            is SuggestionsIntent.OnSnooze -> {
                mark { it.copy(snoozed = it.snoozed + (intent.id to snoozeEnd())) }
            }

            is SuggestionsIntent.OnDismiss -> {
                mark { it.copy(dismissed = it.dismissed + intent.id) }
            }

            is SuggestionsIntent.OnTipTry -> {
                state.value.tip?.let { emit(effect = SuggestionsEffect.TryTip(tip = it)) }
            }

            is SuggestionsIntent.OnTipDone -> {
                state.value.tip?.let { learnt(tips = listOf(it)) }
            }
        }
    }

    private fun vaultChanged(intent: SuggestionsIntent.OnVaultChange) {
        notes = intent.notes
        attachments = intent.attachments
        looking?.cancel()

        looking = launchLogged(message = LOOK_FAILED) {
            delay(timeMillis = LOOK_DELAY_MILLIS)

            found = withContext(context = dispatchers.default) {
                findSuggestions(look(), preferences.kinds)
            }

            hasLooked = true
            shown()
        }
    }

    private suspend fun look(): VaultLook = VaultLook(
        notes = notes,
        texts = noteTextCache.textsOf(vaultPath = vaultPath, notes = notes),
        attachments = attachments,
        today = today(),
        daily = vaultSettingsReader.dailyNotes(vaultPath = vaultPath) ?: DailyNoteSettings.DEFAULT,
        templatesFolder = vaultSettingsReader.templates(vaultPath = vaultPath)?.folder
    )

    private fun shownChanged(isNowShown: Boolean) {
        isShown = isNowShown
        launchLogged(message = LOOK_FAILED) { shown() }
    }

    // What shows: the found less the marked; what the tab shows is seen, so the dot goes.
    private suspend fun shown() {
        val current = marks ?: marksStore.read(vaultPath = vaultPath).also { marks = it }
        val today = today()
        val shows = found.filter { current.shows(suggestion = it, today = today) }
        val ids = shows.map { it.id }.toSet()

        val isNew = !ids.all {
            it in current.seen
        }

        reduce {
            it.copy(
                suggestions = shows,
                isLoading = !hasLooked,
                hasNews = isNew && !isShown
            )
        }

        if (!isShown || !isNew) return
        // Only the ids found now are kept seen, so the marks do not grow for ever.
        save(marks = current.copy(seen = ids))
    }

    private fun act(suggestion: Suggestion) {
        when (suggestion) {
            is Suggestion.TasksLeft -> {
                launchLogged(message = MOVE_FAILED) { move(left = suggestion) }
            }

            is Suggestion.DateComing -> {
                emit(effect = SuggestionsEffect.OpenNote(suggestion.path, suggestion.place))
            }

            is Suggestion.BrokenLink -> {
                emit(effect = SuggestionsEffect.CreateNote(suggestion.path, suggestion.target))
            }

            is Suggestion.Duplicate -> {
                emit(effect = SuggestionsEffect.Compare(suggestion.path, suggestion.copy))
            }
        }
    }

    private suspend fun move(left: Suggestion.TasksLeft) {
        val written = moveTasksToToday(vaultPath = vaultPath, left = left) ?: return

        written.forEach {
            emit(effect = SuggestionsEffect.NoteRewritten(path = it.path, original = it.original))
        }

        found = found - left
        shown()
    }

    private fun mark(change: (SuggestionMarks) -> SuggestionMarks) {
        launchLogged(message = MARK_FAILED) {
            val current = marks ?: marksStore.read(vaultPath = vaultPath)
            save(marks = change(current))
            shown()
        }
    }

    private suspend fun save(marks: SuggestionMarks) {
        this.marks = marks
        marksStore.write(vaultPath = vaultPath, marks = marks)
    }

    private suspend fun preferencesChanged(changed: SuggestionPreferences) {
        val isLookedForAgain = changed.kinds != preferences.kinds
        preferences = changed
        val tip = NextTip.of(preferences = changed, today = today()).takeIf { changed.showsTips }

        val learnt = Tip.entries.count {
            it.name in changed.learnt
        }

        reduce { it.copy(tip = tip, learnt = learnt, showsTips = changed.showsTips) }
        val again = SuggestionsIntent.OnVaultChange(notes = notes, attachments = attachments)
        if (isLookedForAgain && notes.isNotEmpty()) vaultChanged(intent = again)
        if (tip == null || tip.name == changed.tip) return
        preferencesStore.save(preferences = changed.copy(tip = tip.name, tipSince = today()))
    }

    private suspend fun learn(step: String) {
        val tips = Tip.learntBy(step = step).filterNot {
            it.name in preferences.learnt
        }

        if (tips.isNotEmpty()) learnt(tips = tips)
    }

    private fun learnt(tips: List<Tip>) {
        launchLogged(message = PREFERENCES_FAILED) {
            val learnt = preferences.learnt + tips.map { it.name }
            preferencesStore.save(preferences = preferences.copy(learnt = learnt))
        }
    }

    private fun suggestionOf(id: String): Suggestion? = state
        .value
        .suggestions
        .firstOrNull { it.id == id }

    private fun today(): CalendarDate = CalendarDate.today(
        localCalendar = localCalendar,
        clock = clock
    )

    private fun snoozeEnd(): CalendarDate = today().plusDays(days = SNOOZE_DAYS)

    companion object {
        const val LOOK_DELAY_MILLIS = 800L
        private const val SNOOZE_DAYS = 7L
        private const val LOOK_FAILED = "Suggestions could not be looked for"
        private const val MOVE_FAILED = "Tasks could not be moved to today"
        private const val MARK_FAILED = "A suggestion could not be marked"
        private const val PREFERENCES_FAILED = "The suggestions' preferences could not be kept"
    }
}
