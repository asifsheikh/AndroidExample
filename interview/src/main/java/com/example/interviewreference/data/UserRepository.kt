package com.example.interviewreference.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/**
 * --- SENIOR/STAFF ANDROID INTERVIEW REFERENCE: CONCURRENCY PATTERNS ---
 *
 * This repository coordinates user data fetches from Memory Cache and Fake API.
 * It showcases two different approaches to solving the "Global Lock Contention" problem:
 * 1. Solution 1 (Key-Based Mutexes): Locks independently per key.
 * 2. Solution 2 (Request Coalescing): Uses Deferred tasks to coalesce concurrent queries to a single network call.
 */
class UserRepository(
    private val api: FakeApi,
    private val cache: MemoryCache,
    private val scope: CoroutineScope
) {
    // ----------------------------------------------------------------------------
    // Shared concurrency pools
    // ----------------------------------------------------------------------------
    
    // Used by Solution 1: Map of locks dynamically managed per user ID
    private val mutexMap = ConcurrentHashMap<Int, Mutex>()

    // Used by Solution 2: Map of active, in-flight network tasks per user ID
    private val activeRequests = ConcurrentHashMap<Int, Deferred<User>>()
    
    // Shared mutex to safely query/update the request/mutex maps atomically
    private val mapAccessMutex = Mutex()

    /**
     * Retrieves a list of users, caching the results for subsequent queries.
     */
    fun getUsers(): Flow<Result<List<User>>> = flow {
        emit(Result.Loading)
        val remoteData = api.fetchUsers()
        cache.saveAll(remoteData)
        emit(Result.Success(remoteData))
    }.catch { exception ->
        emit(Result.Error(exception))
    }

    /**
     * Default user details fetcher. Defaults to the optimized Request Coalescing implementation.
     */
    fun getUser(id: Int): Flow<Result<User>> = getUserWithRequestCoalescing(id)

    // ============================================================================
    // SOLUTION 1: KEY-BASED MUTEXES (Striped Locking)
    // ============================================================================
    // - Concurrency: High. Concurrent requests for DIFFERENT keys run in parallel.
    // - Duplicates: NO. Concurrent requests for the SAME key lock on the same Mutex.
    // - Trade-off: Simpler code, but threads still suspend waiting at the Mutex.
    // ============================================================================
    fun getUserWithKeyMutex(id: Int): Flow<Result<User>> = flow {
        emit(Result.Loading)

        // 1. Check memory cache outside of lock
        val cachedUser = cache.get(id)
        if (cachedUser != null) {
            emit(Result.Success(cachedUser))
            return@flow
        }

        // 2. Get or create a Mutex for this specific user ID
        val keyMutex = mutexMap.getOrPut(id) { Mutex() }

        // 3. Lock only on this specific user ID
        val userResult = keyMutex.withLock {
            // Double-check the cache inside lock boundary
            val doubleCheck = cache.get(id)
            if (doubleCheck != null) {
                Result.Success(doubleCheck)
            } else {
                try {
                    val remoteUser = api.fetchUser(id)
                    cache.save(remoteUser)
                    Result.Success(remoteUser)
                } catch (e: Exception) {
                    Result.Error(e)
                } finally {
                    // Clean up the mutex map to avoid memory growth over time
                    mutexMap.remove(id)
                }
            }
        }
        emit(userResult)
    }.catch { exception ->
        emit(Result.Error(exception))
    }

    // ============================================================================
    // SOLUTION 2: REQUEST COALESCING (Deferred / Key-Based Async)
    // ============================================================================
    // - Concurrency: Highest. No blocking locks on the fetch path.
    // - Duplicates: NO. Multiple concurrent callers await the same in-flight task.
    // - Trade-off: Requires an injected CoroutineScope to launch deferred tasks.
    // ============================================================================
    fun getUserWithRequestCoalescing(id: Int): Flow<Result<User>> = flow {
        emit(Result.Loading)

        // 1. Check memory cache outside of lock
        val cachedUser = cache.get(id)
        if (cachedUser != null) {
            emit(Result.Success(cachedUser))
            return@flow
        }

        // 2. Retrieve or register the active in-flight request
        val deferred = mapAccessMutex.withLock {
            // Double-check the cache inside lock boundary
            val doubleCheck = cache.get(id)
            if (doubleCheck != null) {
                return@withLock CompletableDeferred(doubleCheck)
            }

            // Return active request, or register and launch a new one
            activeRequests.getOrPut(id) {
                scope.async {
                    try {
                        api.fetchUser(id)
                    } finally {
                        // Ensure active request is cleared from map when finished
                        activeRequests.remove(id)
                    }
                }
            }
        }

        // 3. Await the task. This is key-specific and fully non-blocking.
        val result = try {
            val user = deferred.await()
            cache.save(user)
            Result.Success(user)
        } catch (e: Exception) {
            Result.Error(e)
        }
        emit(result)
    }.catch { exception ->
        emit(Result.Error(exception))
    }
}
