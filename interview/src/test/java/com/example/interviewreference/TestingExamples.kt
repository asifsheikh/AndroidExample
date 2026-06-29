package com.example.interviewreference

import com.example.interviewreference.data.*
import com.example.interviewreference.data.Result
import com.example.interviewreference.ui.MainViewModel
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * --- SENIOR ANDROID INTERVIEW REFERENCE: UNIT TESTING ---
 *
 * This file demonstrates best practices for testing Kotlin Coroutines, Flows, and ViewModels.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TestingExamples {

    // 1. StandardTestDispatcher and TestScope
    // TestScope coordinates virtual clock time.
    private val testDispatcher = StandardTestDispatcher()

    // Mock dependencies
    private lateinit var mockRepository: UserRepository
    private lateinit var viewModel: MainViewModel

    /**
     * Set up testing environment.
     *
     * INTERVIEW TIP:
     * Local JUnit tests run on a pure JVM. Android's main loop (Looper.getMainLooper())
     * is not available, so any call to Dispatchers.Main (like inside viewModelScope)
     * will throw an IllegalStateException.
     * We MUST replace Dispatchers.Main with a TestDispatcher before running tests, and reset it after.
     */
    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        mockRepository = mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /**
     * Test 1: Testing Suspend Functions & Flow Emission using a Fake/Mock.
     */
    @Test
    fun testRepositoryEmitsLoadingAndSuccess() = runTest(testDispatcher) {
        // runTest launches a coroutine in a test environment, skipping actual delay() calls.
        // It provides a TestScope where virtual time is controlled.

        val fakeUsers = listOf(User(1, "Test User", "test@example.com"))

        // Mocking the repository's Flow output using MockK
        coEvery { mockRepository.getUsers() } returns flow {
            emit(Result.Loading)
            emit(Result.Success(fakeUsers))
        }

        // Action: Collect the flow
        val emissions = mutableListOf<Result<List<User>>>()
        val job = launch {
            mockRepository.getUsers().toList(emissions)
        }

        // advanceUntilIdle() runs all pending tasks in the dispatcher queue.
        // Useful because StandardTestDispatcher does not execute tasks instantly;
        // it schedules them to run on virtual time.
        advanceUntilIdle()

        // Assertions
        assertEquals(2, emissions.size)
        assertTrue(emissions[0] is Result.Loading)
        assertEquals(Result.Success(fakeUsers), emissions[1])

        job.cancel()
    }

    /**
     * Test 2: ViewModel State Flow assertion.
     */
    @Test
    fun testViewModelFlowUpdatesUiStateOnSuccess() = runTest(testDispatcher) {
        val fakeUsers = listOf(User(1, "Test User", "test@example.com"))

        coEvery { mockRepository.getUsers() } returns flow {
            emit(Result.Loading)
            emit(Result.Success(fakeUsers))
        }

        // Initialize ViewModel (which internally triggers fetchUsers() in init {})
        viewModel = MainViewModel(mockRepository)

        // Assert Initial State: it starts with defaults (loading false, empty list)
        assertEquals(false, viewModel.uiState.value.isLoading)
        assertEquals(emptyList<User>(), viewModel.uiState.value.users)

        // Run ViewModel's coroutine logic scheduled inside viewModelScope
        advanceUntilIdle()

        // Assert final Success state
        assertEquals(false, viewModel.uiState.value.isLoading)
        assertEquals(fakeUsers, viewModel.uiState.value.users)
        assertEquals(null, viewModel.uiState.value.errorMessage)
    }

    /**
     * Test 3: ViewModel State Flow assertion on Error.
     */
    @Test
    fun testViewModelFlowUpdatesUiStateOnError() = runTest(testDispatcher) {
        val errorMessage = "Network Exception"
        coEvery { mockRepository.getUsers() } returns flow {
            emit(Result.Loading)
            emit(Result.Error(RuntimeException(errorMessage)))
        }

        viewModel = MainViewModel(mockRepository)
        
        // Execute coroutine operations
        advanceUntilIdle()

        // Assert final Error state
        assertEquals(false, viewModel.uiState.value.isLoading)
        assertEquals(emptyList<User>(), viewModel.uiState.value.users)
        assertEquals(errorMessage, viewModel.uiState.value.errorMessage)
    }

    /**
     * --- INTERVIEW DISCUSSION: TESTING COROUTINES & FLOWS ---
     *
     * 1. StandardTestDispatcher vs UnconfinedTestDispatcher:
     *    - `StandardTestDispatcher` does not execute tasks eagerly. You must call `advanceUntilIdle()`, `advanceTimeBy()`,
     *      or `runCurrent()` to progress execution. It provides precise control over timing and race conditions.
     *    - `UnconfinedTestDispatcher` executes tasks eagerly (instantly launches child coroutines). It simplifies simple tests
     *      since you don't need to manually advance time, but it offers less control over complex execution flows.
     *
     * 2. Why runTest is needed:
     *    - `runTest` is the standard coroutine test builder. It automatically skips `delay()` calls, converting them
     *      into virtual clock time. A 10-second delay runs in 0 milliseconds of real time.
     *    - It handles unhandled coroutines exceptions and ensures child coroutines are cleaned up.
     *
     * 3. How to test a Flow:
     *    - You can collect a Flow into a list using `.toList()` inside a launched child coroutine.
     *    - Or use **Turbine**, a library designed specifically for testing flows. Turbine lets you assert emissions
     *      sequentially: `flow.test { assertEquals(Result.Loading, awaitItem()); ... }`.
     *
     * 4. Why mock libraries (like MockK or Mockito) are used:
     *    - They allow decoupling the system under test (SUT) from its dependencies (e.g. Repository or API).
     *    - We stub behaviors using constructs like `coEvery` (MockK) or `when` (Mockito) to simulate specific scenarios
     *      (e.g., success lists, network timeouts, invalid JSON) and assert how the SUT reacts.
     */
}
