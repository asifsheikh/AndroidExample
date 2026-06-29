package com.example.revolut.transactions.domain

import com.example.revolut.transactions.presentation.TransactionEffect
import com.example.revolut.transactions.presentation.TransactionEvent
import com.example.revolut.transactions.presentation.TransactionNext
import com.example.revolut.transactions.presentation.TransactionUiEffect
import com.example.revolut.transactions.presentation.TransactionUiState

/**
 * Pure reducer function for the Transaction Tracker module.
 * Takes the current state and incoming event to return the next state along with
 * any side-effects (business logic or UI-only effects) to execute.
 */
fun update(
    state: TransactionUiState,
    event: TransactionEvent
): TransactionNext = when (event) {
    is TransactionEvent.LoadTransactions -> {
        if (state.isLoading) {
            TransactionNext(state = state)
        } else {
            TransactionNext(
                state = state.copy(isLoading = true, errorMessage = null),
                effects = setOf(TransactionEffect.FetchTransactions(forceRefresh = false))
            )
        }
    }
    is TransactionEvent.TransactionsLoaded -> {
        TransactionNext(
            state = state.copy(
                transactions = event.transactions,
                isLoading = false,
                errorMessage = null
            )
        )
    }
    is TransactionEvent.LoadFailed -> {
        TransactionNext(
            state = state.copy(
                isLoading = false,
                errorMessage = event.error.message ?: "Failed to load transactions"
            ),
            uiEffects = setOf(TransactionUiEffect.ShowToast(event.error.message ?: "Failed to load transactions"))
        )
    }
    is TransactionEvent.SearchQueryChanged -> {
        TransactionNext(
            state = state.copy(searchQuery = event.query)
        )
    }
    is TransactionEvent.RetryClicked -> {
        if (state.isLoading) {
            TransactionNext(state = state)
        } else {
            TransactionNext(
                state = state.copy(isLoading = true, errorMessage = null),
                effects = setOf(TransactionEffect.FetchTransactions(forceRefresh = true))
            )
        }
    }
}
