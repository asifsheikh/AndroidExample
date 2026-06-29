package com.example.revolut.presentation

data class Next(
    val state: UiState,
    val effects: Set<Effect> = emptySet(),
    val uiEffects: Set<UiEffect> = emptySet()
)
