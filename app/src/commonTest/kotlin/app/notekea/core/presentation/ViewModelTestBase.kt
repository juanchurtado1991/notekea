package app.notekea.core.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

/**
 * The set-up every ViewModel test shares: [testDispatcher] is `Dispatchers.Main` while a test runs, so the
 * ViewModel's scope runs on the test's scheduler (`runTest(testDispatcher)`).
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class ViewModelTestBase {
    protected val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setMainDispatcher() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }

    // Runs [body], then cancels the ViewModel's scope: work it never ends, like polling, would keep runTest waiting.
    protected fun runViewModelTest(
        viewModel: () -> ViewModel,
        body: suspend TestScope.() -> Unit
    ) = runTest(testDispatcher) {
        try {
            body()
        } finally {
            viewModel().viewModelScope.cancel()
        }
    }
}
