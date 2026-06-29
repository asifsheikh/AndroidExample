package com.example.revolut.transactions.domain

import com.example.revolut.transactions.data.TransactionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class FetchTransactionsUseCaseTest {

    private val repository: TransactionRepository = mock()
    private val validator: TransactionValidator = mock()
    private val useCase = FetchTransactionsUseCase(repository, validator)

    private val dummyTransactions = listOf(
        Transaction("1", "Starbucks", -12.99, "EUR", 1000L, "Food"),
        Transaction("2", "Salary", 3500.0, "EUR", 2000L, "Income")
    )

    @Test
    fun testInvoke_whenDataValid_returnsTransactions() = runTest {
        whenever(repository.getTransactions(any())).thenReturn(dummyTransactions)
        whenever(validator.validate(any())).thenReturn(TransactionValidator.Result.Valid)

        val result = useCase(forceRefresh = false)

        assertEquals(dummyTransactions, result)
        verify(repository).getTransactions(eq(false))
        verify(validator).validate(eq(dummyTransactions[0]))
        verify(validator).validate(eq(dummyTransactions[1]))
    }

    @Test
    fun testInvoke_whenDataInvalid_throwsException() = runTest {
        whenever(repository.getTransactions(any())).thenReturn(dummyTransactions)
        whenever(validator.validate(any())).thenReturn(TransactionValidator.Result.Invalid(listOf("Negative amount")))

        try {
            useCase(forceRefresh = true)
            fail("Expected RuntimeException to be thrown due to validation failure")
        } catch (e: RuntimeException) {
            assertEquals("Data validation error: Invalid transactions detected", e.message)
        }

        verify(repository).getTransactions(eq(true))
    }

    @Test
    fun testInvoke_whenRepositoryFails_propagatesException() = runTest {
        val networkError = RuntimeException("Network timeout")
        whenever(repository.getTransactions(any())).thenThrow(networkError)

        try {
            useCase(forceRefresh = false)
            fail("Expected repository exception to be propagated")
        } catch (e: RuntimeException) {
            assertEquals(networkError, e)
        }
    }
}
