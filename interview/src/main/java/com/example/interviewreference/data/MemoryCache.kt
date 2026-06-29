package com.example.interviewreference.data

import java.util.concurrent.ConcurrentHashMap

/**
 * --- SENIOR ANDROID INTERVIEW REFERENCE: IN-MEMORY CACHE ---
 *
 * A clean, lightweight in-memory cache implementation.
 * Key Concepts:
 * 1. ConcurrentHashMap: Thread-safe, non-blocking map operations (lock-free reads, CAS writes).
 * 2. Simplicity: Avoids unnecessary mutex locks or suspend modifiers inside the caching layer itself.
 */
class MemoryCache {
    
    private val cache = ConcurrentHashMap<Int, User>()

    /**
     * Saves a single user to the cache.
     */
    fun save(user: User) {
        cache[user.id] = user
    }

    /**
     * Caches a batch list of users.
     */
    fun saveAll(users: List<User>) {
        users.forEach { cache[it.id] = it }
    }

    /**
     * Retrieves a user by ID from the cache. Returns null on a cache miss.
     */
    fun get(id: Int): User? {
        return cache[id]
    }

    /**
     * Clears the cache.
     */
    fun clear() {
        cache.clear()
    }
}
