package com.example.revolut.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.revolut.domain.EffectHandler
import com.example.revolut.domain.update
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CounterViewModel @Inject constructor(
    private val effectHandler: EffectHandler
) : ViewModel() {

    private val _state = MutableStateFlow(UiState())
    val state : StateFlow<UiState> = _state.asStateFlow()

    private val _uiEffect = MutableSharedFlow<UiEffect>()
    val uiEffect: SharedFlow<UiEffect> = _uiEffect.asSharedFlow()

    private val events = Channel<Event>(Channel.UNLIMITED)

    init {
        viewModelScope.launch {
            for (event in events) {
                val next = update(_state.value, event)
                
                // 1. Publish state
                _state.value = next.state

                // 2. Emit UI effects
                next.uiEffects.forEach { uiEffect ->
                    _uiEffect.emit(uiEffect)
                }

                // 3. Execute effects and feed results back into the event loop
                next.effects.forEach { effect ->
                    launch {
                        effectHandler.handle(effect).collect { resultEvent ->
                            onEvent(resultEvent)
                        }
                    }
                }
            }
        }
    }

    fun onEvent(event: Event) {
        events.trySend(event)
    }
}
