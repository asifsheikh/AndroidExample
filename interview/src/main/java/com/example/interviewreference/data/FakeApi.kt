package com.example.interviewreference.data

import kotlinx.coroutines.delay

/**
 * --- SENIOR ANDROID INTERVIEW REFERENCE: FAKE API / NETWORKING ---
 *
 * This class simulates a remote backend API service.
 * Key Concepts:
 * 1. Suspend Functions: Functions that can be paused and resumed.
 * 2. Non-blocking operations: Why [delay] does not freeze the application.
 */
class FakeApi {

    /**
     * Simulates fetching users from a remote backend.
     *
     * INTERVIEW TIP:
     * - A `suspend` function does not block the thread it runs on. It suspends the coroutine.
     * - Under the hood, the Kotlin compiler transforms this into a state machine, passing a
     *   `Continuation` callback to resume execution when the asynchronous operation completes.
     */
    suspend fun fetchUsers(): List<User> {
        // Simulate network latency (1 second).
        // delay() is a suspending function. It yields the thread to other coroutines.
        // It uses a timer to resume this coroutine later without keeping the thread busy.
        delay(1000)

        return listOf(
            User(1, "Alice Smith", "alice.smith@example.com"),
            User(2, "Bob Jones", "bob.jones@example.com"),
            User(3, "Charlie Brown", "charlie.brown@example.com"),
            User(4, "Diana Prince", "diana.prince@example.com"),
            User(5, "Evan Wright", "evan.wright@example.com")
        )
    }

    /**
     * Simulates fetching a single user by ID.
     */
    suspend fun fetchUser(id: Int): User {
        delay(1000)
        return fetchUsers().firstOrNull { it.id == id } 
            ?: throw NoSuchElementException("User with ID $id not found")
    }
}
