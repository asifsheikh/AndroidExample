package com.example.revolut.transactions.domain

import com.example.revolut.transactions.presentation.TransactionEffect
import com.example.revolut.transactions.presentation.TransactionEvent
import kotlinx.coroutines.flow.Flow

/**
 * Interface for processing side-effects in the Transaction Tracker module.
 * Takes a [TransactionEffect] and emits corresponding [TransactionEvent]s.
 */
interface TransactionEffectHandler {
    fun handle(effect: TransactionEffect): Flow<TransactionEvent>
}
