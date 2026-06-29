package com.example.revolut.data

import com.example.revolut.domain.EffectHandler
import com.example.revolut.presentation.Effect
import com.example.revolut.presentation.Event
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

class CounterEffectHandler @Inject constructor(
    private val repository: CounterRepository
) : EffectHandler {

    override fun handle(effect: Effect): Flow<Event> = flow {
        when (effect) {
            Effect.ResetCounter -> {
                try {
                    repository.resetCounter()
                    emit(Event.ResetSucceeded)
                } catch (e: Exception) {
                    emit(Event.ResetFailed)
                }
            }
        }
    }
}
