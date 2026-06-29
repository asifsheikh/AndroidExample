package com.example.revolut.domain

import com.example.revolut.presentation.Effect
import com.example.revolut.presentation.Event
import com.example.revolut.presentation.UiEffect
import com.example.revolut.presentation.UiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateTest {

    @Test
    fun testIncrementClicked() {
        val initialState = UiState(counter = 5)
        val next = update(initialState, Event.IncrementClicked)
        assertEquals(6, next.state.counter)
        assertFalse(next.state.isLoading)
        assertTrue(next.effects.isEmpty())
        assertTrue(next.uiEffects.isEmpty())
    }

    @Test
    fun testDecrementClicked() {
        val initialState = UiState(counter = 5)
        val next = update(initialState, Event.DecrementClicked)
        assertEquals(4, next.state.counter)
        assertFalse(next.state.isLoading)
        assertTrue(next.effects.isEmpty())
        assertTrue(next.uiEffects.isEmpty())
    }

    @Test
    fun testResetClicked() {
        val initialState = UiState(counter = 5, isLoading = false)
        val next = update(initialState, Event.ResetClicked)
        assertEquals(5, next.state.counter)
        assertTrue(next.state.isLoading)
        assertEquals(setOf(Effect.ResetCounter), next.effects)
        assertTrue(next.uiEffects.isEmpty())
    }

    @Test
    fun testResetClickedWhileAlreadyLoading() {
        val initialState = UiState(counter = 5, isLoading = true)
        val next = update(initialState, Event.ResetClicked)
        assertEquals(5, next.state.counter)
        assertTrue(next.state.isLoading)
        assertTrue(next.effects.isEmpty())
        assertTrue(next.uiEffects.isEmpty())
    }

    @Test
    fun testResetSucceeded() {
        val initialState = UiState(counter = 5, isLoading = true)
        val next = update(initialState, Event.ResetSucceeded)
        assertEquals(0, next.state.counter)
        assertFalse(next.state.isLoading)
        assertTrue(next.effects.isEmpty())
        assertTrue(next.uiEffects.isEmpty())
    }

    @Test
    fun testResetFailed() {
        val initialState = UiState(counter = 5, isLoading = true)
        val next = update(initialState, Event.ResetFailed)
        assertEquals(5, next.state.counter)
        assertFalse(next.state.isLoading)
        assertTrue(next.effects.isEmpty())
        assertEquals(setOf(UiEffect.ShowSnackbar("Reset failed")), next.uiEffects)
    }
}
