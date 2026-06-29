package com.example.revolut.data

import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CounterRepositoryImpl @Inject constructor() : CounterRepository {

    private var shouldFail = false

    override suspend fun resetCounter() {
        delay(1000)
        if (shouldFail) {
            throw RuntimeException("Simulated reset failure")
        }
    }

    override fun setShouldFail(fail: Boolean) {
        shouldFail = fail
    }

    override fun getShouldFail(): Boolean {
        return shouldFail
    }
}
