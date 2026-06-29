package com.example.revolut.domain

import com.example.revolut.presentation.Effect
import com.example.revolut.presentation.Event
import kotlinx.coroutines.flow.Flow

interface EffectHandler {
    fun handle(effect: Effect): Flow<Event>
}
