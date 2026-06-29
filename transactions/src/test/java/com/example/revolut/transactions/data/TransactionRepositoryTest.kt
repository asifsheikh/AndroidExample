package com.example.revolut.transactions.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionRepositoryTest {

    private val dummyDtos = listOf(
        TransactionDto("1", "Uber", -15.0, "EUR", 1000L, "Transport"),
        TransactionDto("2", "Salary", 3000.0, "EUR", 2000L, "Income")
    )

    @Test
    fun testGetTransactionsCacheMissAndHit() = runTest {
        val api = FakeApiForTest().apply { returnList = dummyDtos }
        val repository = TransactionRepository(api)

        // 1. Initial call (cache miss)
        val firstResult = repository.getTransactions(forceRefresh = false)
        assertEquals(2, firstResult.size)
        assertEquals("Uber", firstResult[0].title)
        assertEquals(1, api.callCount)

        // 2. Second call (cache hit)
        val secondResult = repository.getTransactions(forceRefresh = false)
        assertEquals(2, secondResult.size)
        
        // Verify API was called EXACTLY once (caching worked)
        assertEquals(1, api.callCount)
    }

    @Test
    fun testForceRefreshBypassesCache() = runTest {
        val api = FakeApiForTest().apply { returnList = dummyDtos }
        val repository = TransactionRepository(api)

        // 1. First fetch
        repository.getTransactions(forceRefresh = false)

        // 2. Force refresh
        repository.getTransactions(forceRefresh = true)

        // Verify API was called twice
        assertEquals(2, api.callCount)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun testConcurrentCacheMissAvoidsDuplicateNetworkCalls() = runTest {
        val api = FakeApiForTest().apply {
            returnList = dummyDtos
            delayMs = 100L // Delay to force concurrency overlap
        }
        val repository = TransactionRepository(api)

        // Trigger 10 concurrent fetches using async
        val deferreds = List(10) {
            async {
                repository.getTransactions(forceRefresh = false)
            }
        }

        val results = deferreds.awaitAll()

        // Verify all concurrent callers got the list successfully
        results.forEach { result ->
            assertEquals(2, result.size)
            assertEquals("Uber", result[0].title)
        }

        // Verify that despite 10 concurrent calls, the API was only queried ONCE because of the Mutex
        assertEquals(1, api.callCount)
    }

    private class FakeApiForTest : TransactionApi {
        var callCount = 0
        var delayMs = 0L
        var returnList = emptyList<TransactionDto>()

        override suspend fun getTransactions(): List<TransactionDto> {
            callCount++
            if (delayMs > 0) {
                delay(delayMs)
            }
            return returnList
        }
    }
}
