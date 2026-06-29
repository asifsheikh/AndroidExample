package com.example.interviewreference

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlin.coroutines.CoroutineContext

/**
 * --- SENIOR ANDROID INTERVIEW REFERENCE: COROUTINES & FLOWS ---
 *
 * This file serves as an educational playground demonstrating Kotlin Coroutines & Reactive Flows.
 */
class CoroutinesPlayground {

    // 1. CoroutineScope
    // Tie asynchronous operations to a lifecycle context.
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    /**
     * Demonstrates essential Coroutines components.
     */
    fun demonstrateCoreBuilders() {
        // 2. launch: Fire-and-forget builder. Returns a Job. Use when you don't need a return value from the execution.
        val job: Job = scope.launch(Dispatchers.IO) {
            println("Running fire-and-forget network call...")
        }

        // 3. async & await: Compute concurrent values. Returns Deferred<T>. Use when you need a result.
        val deferred: Deferred<String> = scope.async(Dispatchers.Default) {
            "Computed data"
        }
        scope.launch {
            val result = deferred.await() // suspends until async completes, returns result
            println("Deferred result: $result")
        }
    }

    /**
     * Demonstrates Scopes and Exception propagation.
     */
    fun demonstrateScopesAndExceptionHandling() {
        // 4. coroutineScope: Use when you want a child failure to immediately cancel all sibling jobs.
        // It propagates failures upwards.
        scope.launch {
            try {
                coroutineScope {
                    launch {
                        delay(500)
                        throw RuntimeException("Failure") // Cancels parent scope and sibling coroutine
                    }
                    launch {
                        delay(1000)
                        println("This will NEVER print because sibling failed")
                    }
                }
            } catch (e: Exception) {
                println("Caught child failure in coroutineScope: ${e.message}")
            }
        }

        // 5. supervisorScope: Use when you want child failures to be isolated.
        // Sibling jobs continue executing even if one fails.
        scope.launch {
            supervisorScope {
                launch {
                    delay(500)
                    throw RuntimeException("Isolated Failure") // Sibling is unaffected
                }
                launch {
                    delay(1000)
                    println("This WILL print because supervisorScope isolates sibling failure")
                }
            }
        }
    }

    /**
     * Demonstrates cancellation.
     */
    fun demonstrateCancellation() {
        val job = scope.launch(Dispatchers.Default) {
            // 6. Cooperative Cancellation: Coroutines are not cancelled forcibly.
            // They must check status (isActive) or call suspending functions that check it (like delay).
            var count = 0
            while (isActive) { // checks cancellation state
                count++
            }
            println("Cancelled cleanly at count: $count")
        }
        
        runBlocking {
            delay(100)
            job.cancelAndJoin() // Cancels the job and waits for its completion
        }
    }

    /**
     * Demonstrates Dispatchers.
     * - Dispatchers.Main: UI updates.
     * - Dispatchers.IO: Network/Disk inputs/outputs.
     * - Dispatchers.Default: CPU heavy computation (sorting lists, encoding images).
     * - Dispatchers.Unconfined: Starts on the caller thread, but resumes on whatever thread suspended it. Avoid in production.
     */
    fun demonstrateDispatchers() {
        scope.launch(Dispatchers.IO) {
            // Perform network request...
            withContext(Dispatchers.Main) {
                // Switch contexts back to Main to update UI
            }
        }
    }

    /**
     * Demonstrates Flow builders and key intermediate operators.
     */
    fun demonstrateFlows() {
        // 7. Flow Builder: Declares a cold stream of values.
        val numbersFlow: Flow<Int> = flow {
            emit(1)
            emit(2)
            emit(3)
        }

        scope.launch {
            val flowA = flowOf("A", "B", "C").delayEach(100)
            val flowB = flowOf(1, 2, 3).delayEach(150)

            // 8. map: Transforms each emission (e.g. converting Models to UI elements).
            numbersFlow.map { it * 10 }

            // 9. filter: Filters emissions based on a condition.
            numbersFlow.filter { it % 2 == 0 }

            // 10. combine: Combines the LATEST values of both flows whenever either flow emits.
            flowA.combine(flowB) { a, b -> "$a$b" }.collect { println("Combine: $it") }

            // 11. zip: Pairs elements pairwise. Wait for BOTH flows to emit corresponding indices (e.g., A1, B2).
            flowA.zip(flowB) { a, b -> "$a$b" }.collect { println("Zip: $it") }
        }
    }

    /**
     * Demonstrates advanced operators.
     */
    fun demonstrateAdvancedFlowOperators() {
        val queryFlow = MutableStateFlow("")

        scope.launch {
            queryFlow
                // 12. debounce: Emits a value ONLY if a specified time window passes without a new emission.
                // Best for: Search queries to prevent firing API requests on every keystroke.
                .debounce(300)
                
                // 13. flatMapLatest: Cancels the previous downstream flow collection if a new value arrives upstream.
                // Best for: Cancelling stale search API queries when the query changes.
                .flatMapLatest { query ->
                    flow { emit("Results for $query") }
                }
                
                // 14. collectLatest: Cancels the block inside collect if a new emission arrives before it finishes.
                .collectLatest { result ->
                    delay(500) // cancelled if new value arrives within 500ms
                    println("Collected latest result: $result")
                }
        }

        // 15. stateIn: Converts a cold Flow into a hot StateFlow inside a scope.
        // SharingStarted.WhileSubscribed(5000) keeps the upstream active for 5 seconds after the last collector leaves
        // (prevents upstream restart during quick rotation changes).
        val stateFlow: StateFlow<Int> = flow { emit(42) }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000), 0)

        // 16. shareIn: Converts a cold Flow into a hot SharedFlow.
        // Best for: Broad-casting events to multiple subscribers (one-off event streams, like toasts/navigation).
        val sharedFlow: SharedFlow<Int> = flow { emit(100) }
            .shareIn(scope, SharingStarted.Lazily, replay = 0)

        // 17. buffer: Runs collector and flow producer in separate coroutines.
        // Prevents slow collector from blocking fast producer.
        val bufferedFlow = flow {
            emit(1)
            emit(2)
        }.buffer() // runs emission concurrently with collection

        // 18. conflate: Skips intermediate emissions if the collector is slow, keeping only the latest.
        val conflatedFlow = flow {
            emit(1)
            emit(2)
        }.conflate()
    }

    // Helper extension function
    private fun <T> Flow<T>.delayEach(ms: Long): Flow<T> = onEach { delay(ms) }
}
