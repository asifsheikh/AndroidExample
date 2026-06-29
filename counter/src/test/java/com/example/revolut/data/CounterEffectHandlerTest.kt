package com.example.revolut.data

import com.example.revolut.presentation.Effect
import com.example.revolut.presentation.Event
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class CounterEffectHandlerTest {

    private val repository = FakeCounterRepository()
    private val effectHandler = CounterEffectHandler(repository)

    @Test
    fun testResetCounterSuccess() = runTest {
        repository.setShouldFail(false)
        val events = effectHandler.handle(Effect.ResetCounter).toList()
        assertEquals(listOf(Event.ResetSucceeded), events)
    }

    @Test
    fun testResetCounterFailure() = runTest {
        repository.setShouldFail(true)
        val events = effectHandler.handle(Effect.ResetCounter).toList()
        assertEquals(listOf(Event.ResetFailed), events)
    }

    private class FakeCounterRepository : CounterRepository {
        private var shouldFail = false

        override suspend fun resetCounter() {
            if (shouldFail) {
                throw RuntimeException("Simulated failure")
            }
        }

        override fun setShouldFail(fail: Boolean) {
            shouldFail = fail
        }

        override fun getShouldFail(): Boolean = shouldFail
    }
}
