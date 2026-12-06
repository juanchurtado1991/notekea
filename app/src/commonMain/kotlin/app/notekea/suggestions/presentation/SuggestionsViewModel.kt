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
import app.notekea.suggestions.domain.LinkMentionsUseCase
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    private val linkMentions: LinkMentionsUseCase,
    private val modelLooks: ModelLooks,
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
    private var asking: Job? = null
    private var lastLook: VaultLook? = null
    private var written: List<Suggestion> = emptyList()
    private var midnight: Job? = null
    private val marking = Mutex()
    private var notes: Collection<NoteEntry> = emptyList()
    private var attachments: Collection<RelativePath> = emptyList()

    init {
        launchLogged(message = PREFERENCES_FAILED) {
            preferencesStore.observe().collect { preferencesChanged(changed = it) }
        }

        launchLogged(message = PREFERENCES_FAILED) {
            steps.collect { learn(step = it) }
        }

        followMidnight()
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

            is SuggestionsIntent.OnModelLook -> {
                askModel()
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
            // Hidden, the tab only needs its dot: a look while the person types would be wasted.
            delay(timeMillis = if (isShown) LOOK_DELAY_MILLIS else HIDDEN_LOOK_DELAY_MILLIS)
            val look = look()
            val kinds = preferences.kinds
            written = withContext(context = dispatchers.default) { findSuggestions(look, kinds) }
            lastLook = look
            withModel(look = look)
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

    // What the code found, with what the model already said; and whether it has something to be asked.
    private suspend fun withModel(look: VaultLook) {
        val kinds = preferences.kinds

        val (said, hasQuestions) = withContext(context = dispatchers.default) {
            modelLooks.of(
                look = look,
                kinds = kinds
            ) to modelLooks.hasQuestions(look = look, kinds = kinds)
        }

        found = written + said
        reduce { it.copy(hasModelQuestions = hasQuestions) }
    }

    // Asked by the person, apart from the looks: a change of the notes does not stop it, and the code's cards
    // never wait for it; each answer shows as it comes.
    private fun askModel() {
        val look = lastLook ?: return
        if (asking?.isActive == true) return
        reduce { it.copy(modelLook = ModelLook.LOOKING) }

        asking = launchLogged(message = MODEL_FAILED) {
            val result = modelLooks.ask(look = look, kinds = preferences.kinds) {
                withModel(look = lastLook ?: look)
                shown()
            }

            withModel(look = lastLook ?: look)
            reduce { it.copy(modelLook = result) }
            shown()
        }
    }

    private fun shownChanged(isNowShown: Boolean) {
        isShown = isNowShown
        val isWaiting = looking?.isActive == true
        if (isNowShown && isWaiting) vaultChanged(intent = again())
        launchLogged(message = LOOK_FAILED) { shown() }
    }

    private fun again() = SuggestionsIntent.OnVaultChange(notes = notes, attachments = attachments)

    // A new day: what is left, coming or waited for changes, and so may the tip. A clock that stood still is a test's.
    private fun followMidnight() {
        midnight?.cancel()
        val now = clock.now()
        val moment = localCalendar.momentOf(instant = now)

        val secondOfDay =
            moment.hour * SECONDS_IN_HOUR + moment.minute * SECONDS_IN_MINUTE + moment.second

        midnight = launchLogged(message = LOOK_FAILED) {
            delay(timeMillis = (SECONDS_IN_DAY - secondOfDay) * MILLIS_IN_SECOND)
            if (clock.now() <= now) return@launchLogged
            preferencesChanged(changed = preferences)
            if (notes.isNotEmpty()) vaultChanged(intent = again())
            followMidnight()
        }
    }

    // What shows: the found less the marked; what the tab shows is seen, so the dot goes.
    private suspend fun shown() = marking.withLock {
        val current = marksOf()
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

        if (!isShown || !isNew) return@withLock
        // Only the ids found now are kept seen, so the marks do not grow for ever.
        save(marks = current.copy(seen = ids))
    }

    // Read once, then held: every change goes through [marking], so none is lost to another.
    private suspend fun marksOf(): SuggestionMarks =
        marks ?: marksStore.read(vaultPath = vaultPath).also { marks = it }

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

            is Suggestion.Contradiction -> {
                emit(effect = SuggestionsEffect.Compare(suggestion.path, suggestion.target))
            }

            is Suggestion.Mentions -> {
                launchLogged(message = LINK_FAILED) { link(mentions = suggestion) }
            }

            is Suggestion.NoCards -> {
                emit(effect = SuggestionsEffect.MakeCards(path = suggestion.path))
                done(suggestion = suggestion)
            }

            is Suggestion.Folder -> {
                emit(
                    effect = SuggestionsEffect.MoveNote(
                        path = suggestion.path,
                        folder = suggestion.folder
                    )
                )

                done(suggestion = suggestion)
            }
        }
    }

    private suspend fun link(mentions: Suggestion.Mentions) {
        val written = linkMentions(
            vaultPath = vaultPath,
            mentions = mentions,
            notes = notes
        ) ?: return

        emit(
            effect = SuggestionsEffect.NoteRewritten(
                path = written.path,
                original = written.original
            )
        )

        done(suggestion = mentions)
    }

    // Done: it goes at once, before the notes' change comes back.
    private fun done(suggestion: Suggestion) {
        written = written - suggestion
        found = found - suggestion
        launchLogged(message = LOOK_FAILED) { shown() }
    }

    private suspend fun move(left: Suggestion.TasksLeft) {
        val rewrites = moveTasksToToday(vaultPath = vaultPath, left = left) ?: return

        rewrites.forEach {
            emit(effect = SuggestionsEffect.NoteRewritten(path = it.path, original = it.original))
        }

        written = written - left
        found = found - left
        shown()
    }

    private fun mark(change: (SuggestionMarks) -> SuggestionMarks) {
        launchLogged(message = MARK_FAILED) {
            marking.withLock { save(marks = change(marksOf())) }
            shown()
        }
    }

    private suspend fun save(marks: SuggestionMarks) {
        val kept = marks.pruned(today = today())
        this.marks = kept
        marksStore.write(vaultPath = vaultPath, marks = kept)
    }

    private suspend fun preferencesChanged(changed: SuggestionPreferences) {
        val isLookedForAgain = changed.kinds != preferences.kinds
        preferences = changed
        val tip = NextTip.of(preferences = changed, today = today()).takeIf { changed.showsTips }

        val learnt = Tip.entries.count {
            it.name in changed.learnt
        }

        reduce { it.copy(tip = tip, learnt = learnt, showsTips = changed.showsTips) }
        if (isLookedForAgain && notes.isNotEmpty()) vaultChanged(intent = again())
        if (tip == null || tip.name == changed.tip) return
        val day = today()

        preferencesStore.update { kept ->
            if (kept.tip == tip.name) {
                kept
            } else {
                kept.copy(tip = tip.name, tipSince = day)
            }
        }
    }

    private fun learn(step: String) {
        val tips = Tip.learntBy(step = step).filterNot {
            it.name in preferences.learnt
        }

        if (tips.isNotEmpty()) learnt(tips = tips)
    }

    private fun learnt(tips: List<Tip>) {
        launchLogged(message = PREFERENCES_FAILED) {
            val names = tips.map { it.name }
            preferencesStore.update { it.copy(learnt = it.learnt + names) }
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
        const val HIDDEN_LOOK_DELAY_MILLIS = 30_000L
        private const val SECONDS_IN_MINUTE = 60
        private const val SECONDS_IN_HOUR = 3_600
        private const val SECONDS_IN_DAY = 86_400L
        private const val MILLIS_IN_SECOND = 1_000L
        private const val SNOOZE_DAYS = 7L
        private const val LOOK_FAILED = "Suggestions could not be looked for"
        private const val MOVE_FAILED = "Tasks could not be moved to today"
        private const val LINK_FAILED = "Mentions could not be linked"
        private const val MODEL_FAILED = "The model could not be asked"
        private const val MARK_FAILED = "A suggestion could not be marked"
        private const val PREFERENCES_FAILED = "The suggestions' preferences could not be kept"
    }
}
