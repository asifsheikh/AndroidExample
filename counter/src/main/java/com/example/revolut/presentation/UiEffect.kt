package com.example.revolut.presentation

sealed interface UiEffect {
    data class ShowSnackbar(val message: String) : UiEffect
}
