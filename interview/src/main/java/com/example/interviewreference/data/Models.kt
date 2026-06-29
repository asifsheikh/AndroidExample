package com.example.interviewreference.data

/**
 * --- SENIOR ANDROID INTERVIEW REFERENCE: MODELS & DATA STRUCTURES ---
 *
 * This file showcases proper modeling in modern Kotlin projects.
 * Key Concepts:
 * 1. Data Classes: Immutability, auto-generated methods (equals, hashCode, toString, copy).
 * 2. Sealed Interfaces vs Sealed Classes: Defining closed hierarchies, compiler exhaustiveness, and when to use which.
 */

/**
 * 1. Data Class Example
 * Represents a user. We mark properties as `val` to enforce immutability.
 *
 * INTERVIEW TIP: Explain that data classes should typically be immutable. If state changes,
 * use [copy] to create a new instance. This prevents accidental state mutation bugs across threads.
 */
data class User(
    val id: Int,
    val name: String,
    val email: String
)

/**
 * 2. Sealed Interface for API/Repository Outcomes
 * Represents the state of a data operation.
 *
 * INTERVIEW TIP: Sealed interfaces are preferred over sealed classes when no state (fields)
 * needs to be inherited by all subclasses. It creates a cleaner representation in Java bytecode
 * and avoids subclass constructor overhead.
 *
 * Benefits of Sealed Hierarchies:
 * - Restricted class hierarchy: all subclasses are known at compile time.
 * - Compiler exhaustiveness: when using `when` expressions, the compiler enforces covering all branches.
 *   No `else` branch is needed, which is safer if new subclasses are added later (breaks compile-time if not handled).
 */
sealed interface Result<out T> {
    data class Success<out T>(val data: T) : Result<T>
    data class Error(val exception: Throwable) : Result<Nothing>
    object Loading : Result<Nothing> // Represented as object singleton because Loading carries no unique data.
}

/**
 * 3. UI State representation
 * Represents the state of the screen. In MVVM/MVI, exposing a single, immutable UI State
 * ensures that the View always reflects a deterministic state.
 */
data class UiState(
    val isLoading: Boolean = false,
    val users: List<User> = emptyList(),
    val selectedUser: User? = null,
    val errorMessage: String? = null
)
