package com.example.revolut.domain

import com.example.revolut.presentation.Event
import com.example.revolut.presentation.Effect
import com.example.revolut.presentation.UiEffect
import com.example.revolut.presentation.UiState
import com.example.revolut.presentation.Next

fun update(
    state: UiState,
    event: Event
): Next = when (event) {
    Event.IncrementClicked -> {
        Next(state = state.copy(counter = state.counter + 1))
    }
    Event.DecrementClicked -> {
        Next(state = state.copy(counter = state.counter - 1))
    }
    Event.ResetClicked -> {
        if (state.isLoading) {
            Next(state = state)
        } else {
            Next(
                state = state.copy(isLoading = true),
                effects = setOf(Effect.ResetCounter)
            )
        }
    }
    Event.ResetSucceeded -> {
        Next(
            state = state.copy(counter = 0, isLoading = false)
        )
    }
    Event.ResetFailed -> {
        Next(
            state = state.copy(isLoading = false),
            uiEffects = setOf(UiEffect.ShowSnackbar("Reset failed"))
        )
    }
}
