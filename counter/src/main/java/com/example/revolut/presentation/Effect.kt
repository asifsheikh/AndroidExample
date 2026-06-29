package com.example.revolut.presentation

sealed interface Effect {
    data object ResetCounter : Effect
}
