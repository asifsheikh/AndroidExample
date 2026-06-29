package com.example.revolut.transactions.ui

import app.cash.turbine.test
import com.example.revolut.transactions.domain.Transaction
import com.example.revolut.transactions.domain.TransactionEffectHandler
import com.example.revolut.transactions.presentation.TransactionEffect
import com.example.revolut.transactions.presentation.TransactionEvent
import com.example.revolut.transactions.presentation.TransactionUiEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val effectHandler: TransactionEffectHandler = mock()
    private lateinit var viewModel: TransactionViewModel

    private val dummyTransactions = listOf(
        Transaction("1", "Starbucks", -12.99, "EUR", 1000L, "Food"),
        Transaction("2", "Salary", 3500.0, "EUR", 2000L, "Income"),
        Transaction("3", "Uber", -18.50, "EUR", 3000L, "Transport")
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testLoadingAndSuccessStateEmitted() = runTest(testDispatcher) {
        whenever(effectHandler.handle(any())).thenAnswer {
            flowOf(TransactionEvent.TransactionsLoaded(dummyTransactions))
        }

        viewModel = TransactionViewModel(effectHandler)

        viewModel.uiState.test {
            // Initial combined state should be loading
            val loadingItem = awaitItem()
            assertTrue(loadingItem.isLoading)
            assertEquals(emptyList<Transaction>(), loadingItem.transactions)

            // Let coroutines execute
            testDispatcher.scheduler.advanceUntilIdle()

            // Verify initial call to load transactions
            verify(effectHandler).handle(eq(TransactionEffect.FetchTransactions(forceRefresh = false)))

            val successItem = awaitItem()
            assertEquals(false, successItem.isLoading)
            assertEquals(3, successItem.transactions.size)
            assertEquals("Starbucks", successItem.transactions[0].title)
        }
    }

    @Test
    fun testErrorStateAndUiEffectEmitted() = runTest(testDispatcher) {
        val errorException = RuntimeException("Network timeout")
        whenever(effectHandler.handle(any())).thenAnswer {
            flowOf(TransactionEvent.LoadFailed(errorException))
        }

        viewModel = TransactionViewModel(effectHandler)

        viewModel.uiState.test {
            val stateTurbine = this
            // Initial loading
            assertTrue(stateTurbine.awaitItem().isLoading)

            // Collect UI effect simultaneously
            viewModel.uiEffect.test {
                val effectTurbine = this
                testDispatcher.scheduler.advanceUntilIdle()

                // Verify error state
                val errorItem = stateTurbine.awaitItem()
                assertEquals(false, errorItem.isLoading)
                assertEquals("Network timeout", errorItem.errorMessage)

                // Verify UI toast effect
                val uiEffect = effectTurbine.awaitItem() as TransactionUiEffect.ShowToast
                assertEquals("Network timeout", uiEffect.message)
            }
        }
    }

    @Test
    fun testSearchFilteringDebounce() = runTest(testDispatcher) {
        whenever(effectHandler.handle(any())).thenAnswer {
            flowOf(TransactionEvent.TransactionsLoaded(dummyTransactions))
        }

        viewModel = TransactionViewModel(effectHandler)

        viewModel.uiState.test {
            // Initial state (Loading)
            assertTrue(awaitItem().isLoading)

            testDispatcher.scheduler.advanceUntilIdle()

            // Success state (unfiltered)
            val initialSuccess = awaitItem()
            assertEquals(3, initialSuccess.transactions.size)

            // Dispatch search query event
            viewModel.onEvent(TransactionEvent.SearchQueryChanged("Star"))

            // Advance by less than debounce (300ms)
            advanceTimeBy(150)
            expectNoEvents() // No filtering applied yet

            // Advance remaining time to complete debounce
            advanceTimeBy(200)

            // Filtered state
            val filteredItem = awaitItem()
            assertEquals(1, filteredItem.transactions.size)
            assertEquals("Starbucks", filteredItem.transactions[0].title)

            // Clear filter
            viewModel.onEvent(TransactionEvent.SearchQueryChanged(""))
            advanceTimeBy(350)

            val clearedItem = awaitItem()
            assertEquals(3, clearedItem.transactions.size)
        }
    }

    @Test
    fun testSearchFilteringByCategory() = runTest(testDispatcher) {
        whenever(effectHandler.handle(any())).thenAnswer {
            flowOf(TransactionEvent.TransactionsLoaded(dummyTransactions))
        }

        viewModel = TransactionViewModel(effectHandler)

        viewModel.uiState.test {
            // Initial loading
            assertTrue(awaitItem().isLoading)

            testDispatcher.scheduler.advanceUntilIdle()

            val initialSuccess = awaitItem()
            assertEquals(3, initialSuccess.transactions.size)

            // Search by category
            viewModel.onEvent(TransactionEvent.SearchQueryChanged("trans"))
            advanceTimeBy(350)

            val filteredItem = awaitItem()
            assertEquals(1, filteredItem.transactions.size)
            assertEquals("Uber", filteredItem.transactions[0].title)
            assertEquals("Transport", filteredItem.transactions[0].category)
        }
    }

    @Test
    fun testRetryClicked_triggersForceRefreshFetch() = runTest(testDispatcher) {
        // First fetch fails, second fetch succeeds on retry
        var callCount = 0
        whenever(effectHandler.handle(any())).thenAnswer {
            callCount++
            if (callCount == 1) {
                flowOf(TransactionEvent.LoadFailed(RuntimeException("Failed")))
            } else {
                flowOf(TransactionEvent.TransactionsLoaded(dummyTransactions))
            }
        }

        viewModel = TransactionViewModel(effectHandler)

        viewModel.uiState.test {
            // Initial loading
            assertTrue(awaitItem().isLoading)

            testDispatcher.scheduler.advanceUntilIdle()

            // State becomes error
            val errorState = awaitItem()
            assertEquals("Failed", errorState.errorMessage)

            // Click retry
            viewModel.onEvent(TransactionEvent.RetryClicked)

            // State goes back to loading (first emission from RetryClicked reducer state update)
            val loadingState = awaitItem()
            assertTrue(loadingState.isLoading)
            assertEquals(null, loadingState.errorMessage)

            testDispatcher.scheduler.advanceUntilIdle()

            // State becomes success
            val successState = awaitItem()
            assertEquals(3, successState.transactions.size)
            assertEquals(false, successState.isLoading)
        }

        // Verify we called handle with forceRefresh = true on retry
        verify(effectHandler).handle(eq(TransactionEffect.FetchTransactions(forceRefresh = true)))
    }
}
