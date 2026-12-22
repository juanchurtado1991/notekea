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
import app.notekea.suggestions.domain.ModelLook
import app.notekea.suggestions.domain.ModelLooks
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
        SuggestionsState()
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
        launchLogged(PREFERENCES_FAILED) {
            preferencesStore.observe().collect { preferencesChanged(it) }
        }

        launchLogged(PREFERENCES_FAILED) {
            steps.collect { learn(it) }
        }

        followMidnight()
    }

    override fun handleIntent(intent: SuggestionsIntent) {
        when (intent) {
            is SuggestionsIntent.OnVaultChange -> {
                vaultChanged(intent)
            }

            is SuggestionsIntent.OnShownChange -> {
                shownChanged(intent.isShown)
            }

            is SuggestionsIntent.OnAct -> {
                suggestionOf(intent.id)?.let { act(it) }
            }

            is SuggestionsIntent.OnSnooze -> {
                mark { it.copy(snoozed = it.snoozed + (intent.id to snoozeEnd())) }
            }

            is SuggestionsIntent.OnDismiss -> {
                mark { it.copy(it.dismissed + intent.id) }
            }

            is SuggestionsIntent.OnModelLook -> {
                askModel()
            }

            is SuggestionsIntent.OnTipTry -> {
                state.value.tip?.let { emit(SuggestionsEffect.TryTip(it)) }
            }

            is SuggestionsIntent.OnTipDone -> {
                state.value.tip?.let { learnt(listOf(it)) }
            }
        }
    }

    private fun vaultChanged(intent: SuggestionsIntent.OnVaultChange) {
        notes = intent.notes
        attachments = intent.attachments
        looking?.cancel()

        looking = launchLogged(LOOK_FAILED) {
            // Hidden, the tab only needs the rail's count: a look while the person types would be wasted.
            delay(if (isShown) LOOK_DELAY_MILLIS else HIDDEN_LOOK_DELAY_MILLIS)
            val look = look()
            val kinds = preferences.kinds
            written = withContext(dispatchers.default) { findSuggestions(look, kinds) }
            lastLook = look
            withModel(look)
            hasLooked = true
            shown()
        }
    }

    private suspend fun look(): VaultLook = VaultLook(
        notes,
        noteTextCache.textsOf(vaultPath, notes),
        attachments,
        today(),
        vaultSettingsReader.dailyNotesOrDefault(vaultPath),
        vaultSettingsReader.templates(vaultPath)?.folder
    )

    // What the code found, with what the model already said; and whether it has something to be asked.
    private suspend fun withModel(look: VaultLook) {
        val kinds = preferences.kinds

        val (said, hasQuestions) = withContext(dispatchers.default) {
            modelLooks.of(
                look = look,
                kinds = kinds
            ) to modelLooks.hasQuestions(look, kinds)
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

        asking = launchLogged(MODEL_FAILED) {
            val result = modelLooks.ask(look, preferences.kinds) {
                withModel(lastLook ?: look)
                shown()
            }

            withModel(lastLook ?: look)
            reduce { it.copy(modelLook = result) }
            shown()
        }
    }

    private fun shownChanged(isNowShown: Boolean) {
        isShown = isNowShown
        val isWaiting = looking?.isActive == true
        if (isNowShown && isWaiting) vaultChanged(again())
    }

    private fun again() = SuggestionsIntent.OnVaultChange(notes, attachments)

    // A new day: what is left, coming or waited for changes, and so may the tip. A clock that stood still is a test's.
    private fun followMidnight() {
        midnight?.cancel()
        val now = clock.now()

        midnight = launchLogged(LOOK_FAILED) {
            delay(localCalendar.momentOf(now).untilNextMidnight)
            if (clock.now() <= now) return@launchLogged
            preferencesChanged(preferences)
            if (notes.isNotEmpty()) vaultChanged(again())
            followMidnight()
        }
    }

    // What shows: the found less the marked.
    private suspend fun shown() = marking.withLock {
        val current = marksOf()
        val today = today()
        val shows = found.filter { current.shows(it, today) }

        reduce {
            it.copy(
                shows,
                isLoading = !hasLooked
            )
        }
    }

    // Read once, then held: every change goes through [marking], so none is lost to another.
    private suspend fun marksOf(): SuggestionMarks = marks ?: marksStore.read(vaultPath = vaultPath).also { marks = it }

    private fun act(suggestion: Suggestion) {
        when (suggestion) {
            is Suggestion.TasksLeft -> {
                launchLogged(MOVE_FAILED) { move(suggestion) }
            }

            is Suggestion.DateComing -> {
                emit(SuggestionsEffect.OpenNote(suggestion.path, suggestion.place))
            }

            is Suggestion.BrokenLink -> {
                emit(SuggestionsEffect.CreateNote(suggestion.path, suggestion.target))
            }

            is Suggestion.Duplicate -> {
                emit(SuggestionsEffect.Compare(suggestion.path, suggestion.copy))
            }

            is Suggestion.Contradiction -> {
                emit(SuggestionsEffect.Compare(suggestion.path, suggestion.target))
            }

            is Suggestion.Mentions -> {
                launchLogged(LINK_FAILED) { link(suggestion) }
            }

            is Suggestion.NoCards -> {
                emit(SuggestionsEffect.MakeCards(suggestion.path))
                done(suggestion)
            }

            is Suggestion.Folder -> {
                emit(
                    SuggestionsEffect.MoveNote(
                        suggestion.path,
                        suggestion.folder
                    )
                )

                done(suggestion)
            }
        }
    }

    private suspend fun link(mentions: Suggestion.Mentions) {
        val written = linkMentions(
            vaultPath,
            mentions,
            notes
        ) ?: return

        emit(
            SuggestionsEffect.NoteRewritten(
                written.path,
                written.original
            )
        )

        done(mentions)
    }

    // Done: it goes at once, before the notes' change comes back.
    private fun done(suggestion: Suggestion) {
        written = written - suggestion
        found = found - suggestion
        launchLogged(LOOK_FAILED) { shown() }
    }

    private suspend fun move(left: Suggestion.TasksLeft) {
        val rewrites = moveTasksToToday(vaultPath, left) ?: return

        rewrites.forEach {
            emit(SuggestionsEffect.NoteRewritten(it.path, it.original))
        }

        written = written - left
        found = found - left
        shown()
    }

    private fun mark(change: (SuggestionMarks) -> SuggestionMarks) {
        launchLogged(MARK_FAILED) {
            marking.withLock { save(change(marksOf())) }
            shown()
        }
    }

    private suspend fun save(marks: SuggestionMarks) {
        val kept = marks.pruned(today())
        this.marks = kept
        marksStore.write(vaultPath, kept)
    }

    private suspend fun preferencesChanged(changed: SuggestionPreferences) {
        val isLookedForAgain = changed.kinds != preferences.kinds
        preferences = changed
        val tip = NextTip.of(preferences = changed, today = today()).takeIf { changed.showsTips }

        val learnt = Tip.entries.count {
            it.name in changed.learnt
        }

        reduce { it.copy(tip = tip, learnt = learnt, showsTips = changed.showsTips) }
        if (isLookedForAgain && notes.isNotEmpty()) vaultChanged(again())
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

        if (tips.isNotEmpty()) learnt(tips)
    }

    private fun learnt(tips: List<Tip>) {
        launchLogged(PREFERENCES_FAILED) {
            val names = tips.map { it.name }
            preferencesStore.update { it.copy(learnt = it.learnt + names) }
        }
    }

    private fun suggestionOf(id: String): Suggestion? = state
        .value
        .suggestions
        .firstOrNull { it.id == id }

    private fun today(): CalendarDate = CalendarDate.today(
        localCalendar,
        clock
    )

    private fun snoozeEnd(): CalendarDate = today().plusDays(SNOOZE_DAYS)

    companion object {
        const val LOOK_DELAY_MILLIS = 800L
        const val HIDDEN_LOOK_DELAY_MILLIS = 30_000L
        private const val SNOOZE_DAYS = 7L
        private const val LOOK_FAILED = "Suggestions could not be looked for"
        private const val MOVE_FAILED = "Tasks could not be moved to today"
        private const val LINK_FAILED = "Mentions could not be linked"
        private const val MODEL_FAILED = "The model could not be asked"
        private const val MARK_FAILED = "A suggestion could not be marked"
        private const val PREFERENCES_FAILED = "The suggestions' preferences could not be kept"
    }
}
