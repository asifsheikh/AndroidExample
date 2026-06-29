package com.example.revolut.presentation

sealed interface Event {
    data object IncrementClicked : Event
    data object DecrementClicked : Event
    data object ResetClicked : Event
    data object ResetSucceeded : Event
    data object ResetFailed : Event
}
