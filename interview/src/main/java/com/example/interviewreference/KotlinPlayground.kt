package com.example.interviewreference

/**
 * --- SENIOR ANDROID INTERVIEW REFERENCE: KOTLIN MODERN LANGUAGE FEATURES ---
 *
 * This file serves as an educational playground demonstrating modern Kotlin capabilities.
 */

// 1. Data Class
// Use when: Modeling immutable value data/objects. Generates toString(), equals(), hashCode(), copy(), componentN().
data class Developer(val name: String, val role: String)

// 2. Sealed Class
// Use when: Defining a closed type hierarchy where subclasses are restricted and compile-time checked (e.g. state management).
sealed class NetworkState {
    object Idle : NetworkState()
    data class Success(val response: String) : NetworkState()
    data class Failure(val error: Throwable) : NetworkState()
}

// 3. Enum Class
// Use when: Modeling a fixed set of constants that don't need distinct subclass states or custom dynamic properties.
enum class Priority { LOW, MEDIUM, HIGH }

// 4. Object Singleton
// Use when: You need exactly one instance of a coordinator or helper class across the app. Safe from concurrent instantiation.
object DatabaseManager {
    val dbName = "app_db"
    fun connect() = "Connected to $dbName"
}

// 5. Companion Object
// Use when: Declaring members (methods/constants) tied to a class name rather than its instances (similar to static in Java).
class ImageLoader {
    companion object {
        const val CACHE_SIZE = 1024
        fun buildUrl(id: String) = "https://images.com/$id"
    }
}

// 6. Inline Function
// Use when: The function accepts a lambda parameter. Marks compiler to copy-paste the function body to reduce JVM call stack overhead.
inline fun measureExecutionTime(block: () -> Unit) {
    val start = System.currentTimeMillis()
    block()
    println("Time: ${System.currentTimeMillis() - start} ms")
}

// 7. Reified Generic Function
// Use when: You need to access the type `T` at runtime (usually for reflection/parsing). Requires function to be `inline`.
inline fun <reified T> checkType(value: Any): Boolean {
    return value is T // Valid because 'reified' keeps class type available at runtime, bypassing Java type erasure.
}

// 8. Extension Function
// Use when: Adding utility functions to a class you do not own (e.g., framework classes like String or View).
fun String.isValidEmail(): Boolean {
    return this.contains("@") && this.endsWith(".com")
}

// 9. Operator Invoke
// Use when: You want to call an object instance like a function (e.g. Use cases in Clean Architecture).
class FormatUserUseCase {
    operator fun invoke(name: String): String = name.lowercase().replaceFirstChar { it.uppercase() }
}

// 10. Lazy Delegation
// Use when: Delaying initialization of a heavy property until the first time it is read. Thread-safe by default.
class Dashboard {
    val analyticsReporter: String by lazy {
        // Expensive initialization block runs once on first access.
        "Heavy Reporter Initialized"
    }
}

// 11. Interface Delegation
// Use when: Implementing an interface by delegating its methods to an existing instance. Avoids inheritance boilerplate.
interface Printer { fun printMessage() }
class BasicPrinter : Printer { override fun printMessage() = println("Printing...") }
class OfficePrinter(delegate: Printer) : Printer by delegate // Implements Printer by delegating calls to BasicPrinter.

class KotlinPlayground {

    fun demonstrateOperatorsAndChecks(input: String?) {
        // 12. Nullable Type
        val nullableStr: String? = input

        // 13. Safe Call Operator (?.)
        // Use when: You want to execute a call on a nullable object only if it is not null, preventing NullPointerException.
        val length = nullableStr?.length

        // 14. Elvis Operator (?:)
        // Use when: You want to return a fallback default value if the preceding expression evaluates to null.
        val safeLength = nullableStr?.length ?: 0

        // 15. require()
        // Use when: Validating arguments passed into a function. Throws IllegalArgumentException if condition is false.
        require(safeLength >= 0) { "Length cannot be negative" }

        // 16. check()
        // Use when: Verifying the internal state of a class or program is valid. Throws IllegalStateException if condition is false.
        val isInitialized = true
        check(isInitialized) { "Internal state must be fully initialized" }

        // 17. takeIf()
        // Use when: You want to retrieve the object if it matches a predicate, otherwise returns null.
        val positiveLength = safeLength.takeIf { it > 0 }

        // 18. takeUnless()
        // Use when: You want to retrieve the object if it does NOT match a predicate, otherwise returns null.
        val nonZeroLength = safeLength.takeUnless { it == 0 }
    }

    /**
     * --- DEMONSTRATION OF ALL FIVE SCOPE FUNCTIONS ---
     *
     * Rules of thumb for selecting scope functions:
     * - Access receiver context as: `this` (implicit) or `it` (lambda parameter).
     * - Return value: the context object itself (apply, also) or the lambda result (let, run, with).
     */
    fun demonstrateScopeFunctions() {
        val dev = Developer("Alice", "Android Engineer")

        // 1. let
        // - Receiver context: 'it'
        // - Returns: Lambda result
        // Use when: Executing a block on a non-null object (often combined with '?.') or mapping values.
        val description = dev.let {
            "Developer name is ${it.name} working as ${it.role}"
        }

        // 2. apply
        // - Receiver context: 'this'
        // - Returns: The context object itself
        // Use when: Configuring an object (e.g. setting margins/properties on views, initializing Intents).
        val configuredDev = dev.apply {
            // inside 'apply', we are in the context of the object, though name/role are vals here.
            println("Configuring developer: $name")
        }

        // 3. also
        // - Receiver context: 'it'
        // - Returns: The context object itself
        // Use when: Performing side-effects that don't modify the object (e.g., logging, printing, writing to cache).
        val verifiedDev = dev.also {
            println("Logged developer data: ${it.name}")
        }

        // 4. run
        // - Receiver context: 'this'
        // - Returns: Lambda result
        // Use when: Configuring an object AND calculating/returning a computation result.
        val validationResult = dev.run {
            name.isNotEmpty() && role.contains("Android")
        }

        // 5. with
        // - Receiver context: 'this' (passed as argument)
        // - Returns: Lambda result
        // Use when: Grouping multiple method calls on a single object without repeating its variable name.
        val greeting = with(dev) {
            "Hello, I am $name, specialized in $role."
        }
    }
}
