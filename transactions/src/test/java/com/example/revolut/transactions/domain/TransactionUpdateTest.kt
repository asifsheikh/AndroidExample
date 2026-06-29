package com.example.revolut.transactions.domain

import com.example.revolut.transactions.presentation.TransactionEffect
import com.example.revolut.transactions.presentation.TransactionEvent
import com.example.revolut.transactions.presentation.TransactionUiEffect
import com.example.revolut.transactions.presentation.TransactionUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionUpdateTest {

    private val dummyTransactions = listOf(
        Transaction("1", "Starbucks", -12.99, "EUR", 1000L, "Food"),
        Transaction("2", "Salary", 3500.0, "EUR", 2000L, "Income")
    )

    @Test
    fun testLoadTransactions_whenNotLoading_updatesStateAndSchedulesFetch() {
        val initialState = TransactionUiState(isLoading = false)
        val next = update(initialState, TransactionEvent.LoadTransactions)

        assertTrue(next.state.isLoading)
        assertEquals(null, next.state.errorMessage)
        assertEquals(setOf(TransactionEffect.FetchTransactions(forceRefresh = false)), next.effects)
        assertTrue(next.uiEffects.isEmpty())
    }

    @Test
    fun testLoadTransactions_whenAlreadyLoading_doesNothing() {
        val initialState = TransactionUiState(isLoading = true)
        val next = update(initialState, TransactionEvent.LoadTransactions)

        assertEquals(initialState, next.state)
        assertTrue(next.effects.isEmpty())
        assertTrue(next.uiEffects.isEmpty())
    }

    @Test
    fun testTransactionsLoaded_updatesStateAndClearsLoading() {
        val initialState = TransactionUiState(isLoading = true, errorMessage = "Previous error")
        val next = update(initialState, TransactionEvent.TransactionsLoaded(dummyTransactions))

        assertEquals(dummyTransactions, next.state.transactions)
        assertEquals(false, next.state.isLoading)
        assertEquals(null, next.state.errorMessage)
        assertTrue(next.effects.isEmpty())
        assertTrue(next.uiEffects.isEmpty())
    }

    @Test
    fun testLoadFailed_updatesErrorAndEmitsUiEffect() {
        val initialState = TransactionUiState(isLoading = true)
        val error = RuntimeException("Network Error")
        val next = update(initialState, TransactionEvent.LoadFailed(error))

        assertEquals(false, next.state.isLoading)
        assertEquals("Network Error", next.state.errorMessage)
        assertTrue(next.effects.isEmpty())
        assertEquals(setOf(TransactionUiEffect.ShowToast("Network Error")), next.uiEffects)
    }

    @Test
    fun testSearchQueryChanged_updatesSearchQuery() {
        val initialState = TransactionUiState(searchQuery = "")
        val next = update(initialState, TransactionEvent.SearchQueryChanged("Star"))

        assertEquals("Star", next.state.searchQuery)
        assertTrue(next.effects.isEmpty())
        assertTrue(next.uiEffects.isEmpty())
    }

    @Test
    fun testRetryClicked_whenNotLoading_updatesStateAndSchedulesFetchWithForceRefresh() {
        val initialState = TransactionUiState(isLoading = false, errorMessage = "Error")
        val next = update(initialState, TransactionEvent.RetryClicked)

        assertTrue(next.state.isLoading)
        assertEquals(null, next.state.errorMessage)
        assertEquals(setOf(TransactionEffect.FetchTransactions(forceRefresh = true)), next.effects)
        assertTrue(next.uiEffects.isEmpty())
    }

    @Test
    fun testRetryClicked_whenAlreadyLoading_doesNothing() {
        val initialState = TransactionUiState(isLoading = true)
        val next = update(initialState, TransactionEvent.RetryClicked)

        assertEquals(initialState, next.state)
        assertTrue(next.effects.isEmpty())
        assertTrue(next.uiEffects.isEmpty())
    }
}
