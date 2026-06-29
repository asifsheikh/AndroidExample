package com.example.revolut.transactions.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

data class User(val id: String, val name: String, val email: String)

interface UserApi {
    suspend fun getUser(id: String): User
}

// ============================================================================
// VERSION 1: BASIC HASHMAP CACHE
// ============================================================================
// - Goal: Simplest possible cache for already fetched users.
// - Problem: HashMap is not thread-safe, so concurrent access can corrupt state.
// - Duplicates: concurrent cache misses can trigger multiple API calls for the same id.
class UserRepositoryV1(private val api: UserApi) {
    private val cache = HashMap<String, User>()

    suspend fun getUser(id: String): User {
        // Read from cache first; otherwise fetch and store the result.
        val cached = cache[id] ?: api.getUser(id).also { cache[id] = it }
        return cached
    }
}

// ============================================================================
// VERSION 2: CONCURRENT HASHMAP CACHE
// ============================================================================
// - Goal: Make individual cache reads/writes safe across threads.
// - Problem: check -> fetch -> write is still not atomic as one operation.
// - Duplicates: concurrent cache misses can still cause a cache stampede.
class UserRepositoryV2(private val api: UserApi) {
    private val cache = ConcurrentHashMap<String, User>()

    suspend fun getUser(id: String): User {
        // Thread-safe map operations, but two callers can still miss at the same time.
        val cached = cache[id] ?: api.getUser(id).also { cache[id] = it }
        return cached
    }
}

// ============================================================================
// VERSION 3: CONCURRENT HASHMAP + MUTEX (Double-Checked Locking)
// ============================================================================
// - Goal: Prevent duplicate API calls by locking cache misses.
// - Same key: second caller re-checks the cache inside the lock and avoids a duplicate call.
// - Tradeoff: API call happens while holding one global lock, so different ids wait too.
class UserRepositoryV3(private val api: UserApi) {
    private val cache = ConcurrentHashMap<String, User>()
    private val mutex = Mutex()

    suspend fun getUser(id: String): User {
        // Fast path: cached users avoid the mutex.
        cache[id]?.let { return it }

        mutex.withLock {
            // Double-check after acquiring the lock; another caller may have just cached it.
            cache[id]?.let { return it }

            // Correct but coarse: this network call blocks cache misses for every other id.
            return api.getUser(id).also { cache[id] = it }
        }
    }
}

// ============================================================================
// VERSION 4: REQUEST COALESCING (Mutex + Deferred per Key)
// ============================================================================
// - Goal: Cache completed users and share in-flight requests for the same user id.
// - Same key: concurrent callers await the same Deferred, so only one API call is made.
// - Different keys: only the short bookkeeping block is locked; API calls still run in parallel.
// - Invariant: before an active request is removed, a successful result is already cached.
class UserRepositoryV4(private val api: UserApi, private val scope: CoroutineScope) {
    private val cache = ConcurrentHashMap<String, User>()
    private val activeRequests = ConcurrentHashMap<String, Deferred<User>>()
    private val mutex = Mutex()

    suspend fun getUser(id: String): User {
        // Fast path: cached users do not need locking or network work.
        cache[id]?.let { return it }

        val deferred = mutex.withLock {
            // Double-check after acquiring the lock; another caller may have just cached it.
            cache[id]?.let { return@withLock CompletableDeferred(it) }

            // Reuse an existing in-flight request, or create exactly one for this id.
            activeRequests.getOrPut(id) {
                scope.async {
                    try {
                        // Cache before clearing activeRequests to avoid a duplicate-call race.
                        api.getUser(id).also { cache[id] = it }
                    } finally {
                        activeRequests.remove(id)
                    }
                }
            }
        }

        return deferred.await()
    }
}
