package com.example.revolut.presentation

import app.cash.turbine.test
import com.example.revolut.domain.EffectHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CounterViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val fakeEffectHandler = FakeEffectHandler()
    private lateinit var viewModel: CounterViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = CounterViewModel(fakeEffectHandler)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialState() = runTest(testDispatcher) {
        assertEquals(UiState(counter = 0, isLoading = false), viewModel.state.value)
    }

    @Test
    fun testIncrementAndDecrementEvents() = runTest(testDispatcher) {
        viewModel.onEvent(Event.IncrementClicked)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, viewModel.state.value.counter)

        viewModel.onEvent(Event.DecrementClicked)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0, viewModel.state.value.counter)
    }

    @Test
    fun testResetFlowSuccess() = runTest(testDispatcher) {
        fakeEffectHandler.shouldFail = false

        viewModel.state.test {
            // First item emitted is initial state
            assertEquals(0, awaitItem().counter)

            viewModel.onEvent(Event.ResetClicked)
            
            // Advance time to run the first event loop cycle
            testDispatcher.scheduler.advanceUntilIdle()

            // State should transition to loading
            val loadingState = awaitItem()
            assertEquals(0, loadingState.counter)
            assertEquals(true, loadingState.isLoading)

            // State should transition to success state (counter=0, isLoading=false)
            val successState = awaitItem()
            assertEquals(0, successState.counter)
            assertEquals(false, successState.isLoading)
        }
    }

    @Test
    fun testResetFlowFailure() = runTest(testDispatcher) {
        fakeEffectHandler.shouldFail = true

        viewModel.uiEffect.test {
            viewModel.state.test {
                assertEquals(0, awaitItem().counter)

                viewModel.onEvent(Event.ResetClicked)
                testDispatcher.scheduler.advanceUntilIdle()

                // State transitions to loading
                val loadingState = awaitItem()
                assertEquals(true, loadingState.isLoading)

                // State transitions back to not loading on failure
                val failureState = awaitItem()
                assertEquals(false, failureState.isLoading)
            }

            // Verify the UI effect ShowSnackbar is emitted
            val effect = awaitItem()
            assertEquals(UiEffect.ShowSnackbar("Reset failed"), effect)
        }
    }

    private class FakeEffectHandler : EffectHandler {
        var shouldFail = false

        override fun handle(effect: Effect): Flow<Event> = flow {
            when (effect) {
                Effect.ResetCounter -> {
                    if (shouldFail) {
                        emit(Event.ResetFailed)
                    } else {
                        emit(Event.ResetSucceeded)
                    }
                }
            }
        }
    }
}
