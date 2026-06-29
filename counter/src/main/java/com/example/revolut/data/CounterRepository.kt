package com.example.revolut.data

interface CounterRepository {
    suspend fun resetCounter()
    fun setShouldFail(fail: Boolean)
    fun getShouldFail(): Boolean
}
