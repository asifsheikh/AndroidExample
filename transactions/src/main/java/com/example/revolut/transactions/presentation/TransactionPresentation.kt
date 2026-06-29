package com.example.revolut.transactions.presentation

import com.example.revolut.transactions.domain.Transaction

/**
 * --- TRANSACTIONS PRESENTATION LAYER MODELS ---
 *
 * This file consolidates the UI State, Events, and Effects used by the MVI / Presentation architecture.
 */

data class TransactionUiState(
    val transactions: List<Transaction> = emptyList(),
    val searchQuery: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

sealed interface TransactionUiEffect {
    data class ShowToast(val message: String) : TransactionUiEffect
}

sealed interface TransactionEffect {
    data class FetchTransactions(val forceRefresh: Boolean) : TransactionEffect
}

sealed interface TransactionEvent {
    data object LoadTransactions : TransactionEvent
    data class TransactionsLoaded(val transactions: List<Transaction>) : TransactionEvent
    data class LoadFailed(val error: Throwable) : TransactionEvent
    data class SearchQueryChanged(val query: String) : TransactionEvent
    data object RetryClicked : TransactionEvent
}

data class TransactionNext(
    val state: TransactionUiState,
    val effects: Set<TransactionEffect> = emptySet(),
    val uiEffects: Set<TransactionUiEffect> = emptySet()
)

fun doSomeWork() : Boolean{
    runCatching {
        // Preserved helper logic from TransactionEvent.kt
    }.onSuccess {
        // Success block
    }.onFailure {
        // Failure block
    }
    return runCatching {  }.isSuccess
}
