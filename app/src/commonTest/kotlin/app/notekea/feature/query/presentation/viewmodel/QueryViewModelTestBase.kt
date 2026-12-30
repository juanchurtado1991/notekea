package app.notekea.feature.query.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.FakeModelReadinessSource
import app.notekea.core.notes.domain.files.CreateNotes
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.frontmatter.SetPropertyUseCase
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.properties.FakePropertyPreferencesStore
import app.notekea.core.notes.domain.properties.PropertyPreferences
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.query.data.GhostQueryJsonReader
import app.notekea.feature.query.domain.BuildQueryCatalogUseCase
import app.notekea.feature.query.domain.RunQueryUseCase
import app.notekea.feature.query.domain.describe.TranslateQueryUseCase
import app.notekea.feature.query.domain.save.QueryYaml
import app.notekea.feature.query.domain.save.SaveQueryUseCase
import app.notekea.feature.query.presentation.model.QueryIntent
import app.notekea.feature.query.presentation.viewmodel.QueryTestData.NOTES
import app.notekea.feature.query.presentation.viewmodel.QueryTestData.VAULT
import kotlin.test.AfterTest
import kotlin.time.Clock
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

internal fun queryViewModel(
    dispatchers: AppDispatchers,
    store: FakeNoteContentStore,
    properties: FakePropertyPreferencesStore = FakePropertyPreferencesStore(),
    preferences: KeptQuery = KeptQuery(),
    files: FakeNoteFileOperations = FakeNoteFileOperations(),
    engine: FakeLlmEngine = FakeLlmEngine(),
    readiness: FakeModelReadinessSource = FakeModelReadinessSource()
): QueryViewModel {
    val apply = ApplyLinkUpdatesUseCase(store)

    return QueryViewModel(
        VAULT,
        RunQueryUseCase(),
        BuildQueryCatalogUseCase(),
        SetPropertyUseCase(store, apply),
        SaveQueryUseCase(store, apply, QueryYaml()),
        preferences,
        TranslateQueryUseCase(engine, GhostQueryJsonReader()),
        FakeLocalCalendar(),
        Clock.System,
        dispatchers,
        properties,
        CreateNotes.withoutProperties(files),
        readiness
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
internal abstract class QueryViewModelTestBase(
    initial: PropertyPreferences = PropertyPreferences()
) : ViewModelTestBase() {
    protected val store = FakeNoteContentStore()
    protected val files = FakeNoteFileOperations()
    protected val preferences = KeptQuery()
    protected val properties = FakePropertyPreferencesStore(initial)
    protected val engine = FakeLlmEngine()
    protected val readiness = FakeModelReadinessSource()

    protected val viewModel by lazy {
        queryViewModel(FakeAppDispatchers(testDispatcher), store, properties, preferences, files, engine, readiness)
    }

    @AfterTest
    fun tearDown() {
        viewModel.viewModelScope.cancel()
    }

    protected fun TestScope.show() {
        viewModel.onIntent(QueryIntent.OnNotesChange(NOTES))
        viewModel.onIntent(QueryIntent.OnShownChange(true))
        advanceUntilIdle()
    }
}
