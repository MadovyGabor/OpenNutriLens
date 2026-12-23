package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.Error
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.error.readOrNull
import com.mgdevlab.opennutrilens.core.domain.error.retryReads
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.presentation.AppViewModel
import com.mgdevlab.opennutrilens.core.presentation.utils.UiText
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarAction
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarEvent
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarKind
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarSignal
import com.mgdevlab.opennutrilens.resources.Res
import com.mgdevlab.opennutrilens.resources.app_name
import com.mgdevlab.opennutrilens.resources.app_tagline
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CoreFoundationTest {

    private enum class SampleError : Error { NETWORK_TIMEOUT }

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiTextStringResEqualityUsesStructuralArrayComparison() {
        val first = UiText.StringRes(Res.string.app_name, arrayOf("a", 42))
        val second = UiText.StringRes(Res.string.app_name, arrayOf("a", 42))
        val differentArgs = UiText.StringRes(Res.string.app_name, arrayOf("b", 42))
        val differentRes = UiText.StringRes(Res.string.app_tagline, arrayOf("a", 42))

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertNotEquals(first, differentArgs)
        assertNotEquals(first, differentRes)
    }

    @Test
    fun operationResultCarriesSuccessOrTypedError() {
        val success: OperationResult<Int, SampleError> = OperationResult.Success(10)
        val failure: OperationResult<Int, SampleError> = OperationResult.Error(SampleError.NETWORK_TIMEOUT)

        assertTrue(success is OperationResult.Success && success.data == 10)
        assertTrue(failure is OperationResult.Error && failure.error == SampleError.NETWORK_TIMEOUT)
    }

    @Test
    fun retryReadsRetriesTransientFailuresAndPropagatesTerminalFailure() = runTest {
        var attempts = 0
        val recoveringFlow = flow {
            attempts++
            if (attempts < 3) throw IllegalStateException("transient")
            emit("ok")
        }.retryReads(delaysMillis = listOf(1L, 1L, 1L))

        assertEquals("ok", recoveringFlow.first())
        assertEquals(3, attempts)

        var terminalAttempts = 0
        val failingFlow = flow<String> {
            terminalAttempts++
            throw IllegalStateException("permanent")
        }.retryReads(delaysMillis = listOf(1L, 1L))

        assertFailsWith<IllegalStateException> {
            failingFlow.first()
        }
        assertEquals(3, terminalAttempts)
    }

    @Test
    fun readOrNullReturnsNullOnExceptionAndRethrowsCancellation() = runTest {
        val recovered = readOrNull<String> { throw IllegalStateException("io failure") }
        assertNull(recovered)

        assertFailsWith<CancellationException> {
            readOrNull<String> { throw CancellationException("cancelled") }
        }
    }

    @Test
    fun snackbarControllerDeduplicatesAndDismissesProperly() = runTest {
        val controller = SnackbarController()
        val event = SnackbarEvent(
            message = UiText.DynamicString("Saved"),
            action = SnackbarAction("Undo") {},
            kind = SnackbarKind.SUCCESS,
        )

        controller.showSnackbar(event)
        controller.showSnackbar(event.copy()) // Duplicate key should be ignored

        assertEquals(1, controller.liveEvents.value.size)
        val received = controller.events.first()
        assertEquals(event, received)

        controller.onDismissed(event)
        assertTrue(controller.liveEvents.value.isEmpty())

        controller.showSnackbar(SnackbarEvent(UiText.DynamicString("First")))
        controller.dismiss()
        assertTrue(controller.liveEvents.value.isEmpty())
        assertEquals(SnackbarSignal.Dismiss, controller.signals.first())
    }

    @Test
    fun appViewModelHandlesStartupSuccessFailureAndRetry() = runTest(testDispatcher) {
        var shouldFail = true
        val prefsFlow = MutableStateFlow(AppPreferences(languageTag = null, isOnboardingCompleted = false))
        val repo = object : AppPreferencesRepository {
            override fun observePreferences(): Flow<AppPreferences> = flow {
                if (shouldFail) throw IllegalStateException("db locked")
                prefsFlow.collect { emit(it) }
            }

            override suspend fun setLanguageTag(
                languageTag: String?,
            ): OperationResult<Unit, AppPreferencesError> {
                prefsFlow.value = prefsFlow.value.copy(languageTag = languageTag)
                return OperationResult.Success(Unit)
            }

            override suspend fun setThemeMode(
                themeMode: ThemeMode,
            ): OperationResult<Unit, AppPreferencesError> {
                prefsFlow.value = prefsFlow.value.copy(themeMode = themeMode)
                return OperationResult.Success(Unit)
            }

            override suspend fun setAiModelTier(
                aiModelTier: AiModelTier,
            ): OperationResult<Unit, AppPreferencesError> {
                prefsFlow.value = prefsFlow.value.copy(aiModelTier = aiModelTier)
                return OperationResult.Success(Unit)
            }

            override suspend fun setOnboardingCompleted(
                completed: Boolean,
            ): OperationResult<Unit, AppPreferencesError> {
                prefsFlow.value = prefsFlow.value.copy(isOnboardingCompleted = completed)
                return OperationResult.Success(Unit)
            }

            override suspend fun setHealthConnectSyncEnabled(
                enabled: Boolean,
            ): OperationResult<Unit, AppPreferencesError> {
                prefsFlow.value = prefsFlow.value.copy(healthConnectSyncEnabled = enabled)
                return OperationResult.Success(Unit)
            }

            override suspend fun setModelOverrides(
                fastModelId: String?,
                complexModelId: String?,
                liteModelId: String?,
            ): OperationResult<Unit, AppPreferencesError> {
                prefsFlow.value = prefsFlow.value.copy(
                    liteModelIdOverride = liteModelId,
                    fastModelIdOverride = fastModelId,
                    complexModelIdOverride = complexModelId,
                )
                return OperationResult.Success(Unit)
            }
        }
        val snackbarController = SnackbarController()
        val viewModel = AppViewModel(
            appPreferencesRepository = repo,
            snackbarController = snackbarController,
            retryDelaysMillis = listOf(1L, 1L),
            applyLocaleImmediately = {},
        )

        advanceUntilIdle()
        assertTrue(viewModel.failed.value)
        assertNull(viewModel.state.value)

        shouldFail = false
        viewModel.retry()
        advanceUntilIdle()

        assertFalse(viewModel.failed.value)
        assertEquals(null, viewModel.state.value?.languageTag)

        viewModel.onStartReady()
        assertTrue(viewModel.startReady.value)

        viewModel.setLanguage("hu")
        advanceUntilIdle()
        assertEquals("hu", viewModel.state.value?.languageTag)
    }
}
