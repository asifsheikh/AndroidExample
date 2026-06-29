package com.example.revolut.transactions.data

import com.example.revolut.transactions.domain.FetchTransactionsUseCase
import com.example.revolut.transactions.domain.TransactionEffectHandler
import com.example.revolut.transactions.presentation.TransactionEffect
import com.example.revolut.transactions.presentation.TransactionEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/**
 * Implementation of [TransactionEffectHandler] that routes side-effects
 * through domain Use Cases.
 */
class TransactionEffectHandlerImpl @Inject constructor(
    private val fetchTransactionsUseCase: FetchTransactionsUseCase
) : TransactionEffectHandler {

    override fun handle(effect: TransactionEffect): Flow<TransactionEvent> = flow {
        when (effect) {
            is TransactionEffect.FetchTransactions -> {
                try {
                    val list = fetchTransactionsUseCase(effect.forceRefresh)
                    emit(TransactionEvent.TransactionsLoaded(list))
                } catch (e: Exception) {
                    emit(TransactionEvent.LoadFailed(e))
                }
            }
        }
    }
}
