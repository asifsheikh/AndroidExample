package com.example.revolut.transactions.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.revolut.transactions.domain.TransactionEffectHandler
import com.example.revolut.transactions.domain.update
import com.example.revolut.transactions.presentation.TransactionEffect
import com.example.revolut.transactions.presentation.TransactionEvent
import com.example.revolut.transactions.presentation.TransactionUiEffect
import com.example.revolut.transactions.presentation.TransactionUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

/**
 * ViewModel orchestrating the MVI event loop for the Transaction Tracker screen.
 * It processes incoming events sequentially through a Channel, updates raw state,
 * runs asynchronous side-effects, and emits UI effects.
 */
@OptIn(FlowPreview::class)
@HiltViewModel
class TransactionViewModel @Inject constructor(
    private val effectHandler: TransactionEffectHandler
) : ViewModel() {

    // Internal raw state machine state
    private val _state = MutableStateFlow(TransactionUiState())

    // Event loop input channel
    private val events = Channel<TransactionEvent>(Channel.UNLIMITED)

    // UI Effects stream (e.g. show toast messages)
    private val _uiEffect = MutableSharedFlow<TransactionUiEffect>()
    val uiEffect: SharedFlow<TransactionUiEffect> = _uiEffect.asSharedFlow()

    // Expose debounced and filtered state to the UI layer.
    // We combine the state's raw components to apply a 300ms debounce on the search filtering logic.
    val uiState: StateFlow<TransactionUiState> = combine(
        _state.map { it.searchQuery }
            .distinctUntilChanged()
            .debounce { query ->
                if (query.isEmpty()) 0L else 300L // Emit initial/empty query immediately, debounce typing by 300ms
            },
        _state.map { it.transactions }.distinctUntilChanged(),
        _state.map { it.isLoading }.distinctUntilChanged(),
        _state.map { it.errorMessage }.distinctUntilChanged()
    ) { query, list, isLoading, errorMessage ->
        val filtered = if (query.isBlank()) {
            list
        } else {
            val lowerQuery = query.lowercase(Locale.getDefault())
            list.filter { tx ->
                tx.title.lowercase(Locale.getDefault()).contains(lowerQuery) ||
                        tx.category.lowercase(Locale.getDefault()).contains(lowerQuery)
            }
        }
        TransactionUiState(
            transactions = filtered,
            searchQuery = query,
            isLoading = isLoading,
            errorMessage = errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TransactionUiState(isLoading = true)
    )

    init {
        // Run the event loop on viewModelScope
        viewModelScope.launch {
            for (event in events) {
                val next = update(_state.value, event)

                // 1. Update internal state
                _state.value = next.state

                // 2. Emit UI effects
                next.uiEffects.forEach { uiEffect ->
                    _uiEffect.emit(uiEffect)
                }

                // 3. Execute async side-effects
                next.effects.forEach { effect ->
                    launch {
                        effectHandler.handle(effect).collect { resultEvent ->
                            onEvent(resultEvent)
                        }
                    }
                }
            }
        }

        // Trigger initial data load
        onEvent(TransactionEvent.LoadTransactions)
    }

    /**
     * Entry point to dispatch any UI event into the MVI event loop.
     */
    fun onEvent(event: TransactionEvent) {
        events.trySend(event)
    }

}
