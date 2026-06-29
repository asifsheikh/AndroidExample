package com.example.revolut.transactions.data

import com.example.revolut.transactions.domain.Transaction
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TransactionRepository @Inject constructor(
    private val api: TransactionApi
) {

    /**
     * Why ConcurrentHashMap?
     * 1. Thread-safety: Standard java.util.HashMap is NOT thread-safe. Concurrent modifications 
     *    from multiple threads (e.g. background threads performing concurrent cache queries/writes) 
     *    can cause infinite loops, data corruption, or ConcurrentModificationExceptions.
     * 2. Performance: ConcurrentHashMap uses lock-free read operations and segmented lock/CAS write 
     *    operations. Multiple threads can read concurrently without any block/waiting, which is 
     *    highly efficient compared to synchronizing the entire Map object (e.g. via Collections.synchronizedMap).
     */
    private val cache = ConcurrentHashMap<String, Transaction>()

    /**
     * Why Mutex?
     * While ConcurrentHashMap handles safe thread-access for insertions and lookups, it cannot 
     * synchronize multi-step operations (like check-then-act cache-miss fetches).
     * 
     * Race Condition Example:
     * If 5 threads concurrently request getTransactions() when the cache is empty:
     * 1. All 5 threads will check the cache and see a cache miss.
     * 2. All 5 threads will concurrently trigger the API network request.
     * 3. This leads to duplicate work, wasted bandwidth, and server overload.
     * 
     * Solution:
     * We use a Mutex (Mutual Exclusion lock) to ensure only ONE thread executes the network fetch 
     * block at a time. The first thread locks the mutex, fetches from the API, populates the cache, 
     * and releases the lock. The remaining threads wait at the lock, and once acquired, they immediately 
     * find the loaded transactions in the cache, avoiding duplicate network fetches.
     */
    private val mutex = Mutex()

    suspend fun getTransactions(forceRefresh: Boolean = false): List<Transaction> {
        if (!forceRefresh && cache.isNotEmpty()) {
            return cache.values.toList()
        }

        mutex.withLock {
            // Double-check lock pattern: Another thread might have completed the fetch while we were waiting at the lock
            if (!forceRefresh && cache.isNotEmpty()) {
                return cache.values.toList()
            }

            val dtos = api.getTransactions()
            val domainList = dtos.toDomainList()
            
            if (forceRefresh) {
                cache.clear()
            }
            domainList.forEach { transaction ->
                cache[transaction.id] = transaction
            }
            
            return domainList
        }
    }

    suspend fun getTransactionById(id: String): Transaction? {
        val cached = cache[id]
        if (cached != null) {
            return cached
        }

        mutex.withLock {
            val doubleCheck = cache[id]
            if (doubleCheck != null) {
                return doubleCheck
            }

            getTransactions(forceRefresh = false)
            return cache[id]
        }
    }

    fun clearCache() {
        cache.clear()
    }
}
