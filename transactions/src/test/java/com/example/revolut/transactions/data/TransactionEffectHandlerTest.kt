package com.example.revolut.transactions.data

import app.cash.turbine.test
import com.example.revolut.transactions.domain.FetchTransactionsUseCase
import com.example.revolut.transactions.domain.Transaction
import com.example.revolut.transactions.presentation.TransactionEffect
import com.example.revolut.transactions.presentation.TransactionEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionEffectHandlerTest {

    private val fetchTransactionsUseCase: FetchTransactionsUseCase = mock()
    private val effectHandler = TransactionEffectHandlerImpl(fetchTransactionsUseCase)

    private val dummyTransactions = listOf(
        Transaction("1", "Starbucks", -12.99, "EUR", 1000L, "Food"),
        Transaction("2", "Salary", 3500.0, "EUR", 2000L, "Income")
    )

    @Test
    fun testHandleFetchTransactions_success() = runTest {
        whenever(fetchTransactionsUseCase(any())).thenReturn(dummyTransactions)

        effectHandler.handle(TransactionEffect.FetchTransactions(forceRefresh = false)).test {
            val event = awaitItem() as TransactionEvent.TransactionsLoaded
            assertEquals(dummyTransactions, event.transactions)
            awaitComplete()
        }

        verify(fetchTransactionsUseCase).invoke(eq(false))
    }

    @Test
    fun testHandleFetchTransactions_failure_emitsLoadFailed() = runTest {
        val errorException = RuntimeException("Error occurred")
        whenever(fetchTransactionsUseCase(any())).thenThrow(errorException)

        effectHandler.handle(TransactionEffect.FetchTransactions(forceRefresh = true)).test {
            val event = awaitItem() as TransactionEvent.LoadFailed
            assertEquals(errorException, event.error)
            awaitComplete()
        }

        verify(fetchTransactionsUseCase).invoke(eq(true))
    }
}
