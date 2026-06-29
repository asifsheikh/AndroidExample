package com.example.interviewreference.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.interviewreference.data.Result
import com.example.interviewreference.data.UiState
import com.example.interviewreference.data.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * --- SENIOR ANDROID INTERVIEW REFERENCE: VIEWMODEL & STATEFLOW ---
 *
 * This ViewModel coordinates loading and displaying user data.
 * Key Concepts:
 * 1. Unidirectional Data Flow (UDF): View emits events -> ViewModel updates State -> View observes State.
 * 2. Encapsulated StateFlow: Keeping mutability private.
 * 3. viewModelScope: Built-in coroutine scope tied to the ViewModel lifecycle.
 */
class MainViewModel(
    private val repository: UserRepository
) : ViewModel() {

    // 1. Private Mutable StateFlow
    // This holds the mutable state. It is private to prevent the View (Activity/Fragment)
    // or other external components from directly modifying the ViewModel's state.
    private val _uiState = MutableStateFlow(UiState())

    // 2. Public Read-Only StateFlow
    // We expose a read-only StateFlow using `asStateFlow()`.
    // The UI consumes this to render updates, maintaining strict separation of concerns.
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        fetchUsers()
    }

    /**
     * Fetches users from the repository and updates UI State.
     */
    fun fetchUsers() {
        // We use viewModelScope.launch to run the async operation.
        // viewModelScope executes on Dispatchers.Main.immediate by default.
        viewModelScope.launch {
            repository.getUsers().collect { result ->
                // We use MutableStateFlow.update { ... } to safely change state.
                // This is thread-safe and prevents race conditions when updating fields concurrently.
                _uiState.update { currentState ->
                    when (result) {
                        is Result.Loading -> {
                            currentState.copy(
                                isLoading = true,
                                errorMessage = null
                            )
                        }
                        is Result.Success -> {
                            currentState.copy(
                                isLoading = false,
                                users = result.data,
                                errorMessage = null
                            )
                        }
                        is Result.Error -> {
                            currentState.copy(
                                isLoading = false,
                                errorMessage = result.exception.localizedMessage ?: "An error occurred"
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Fetches details of a single user by ID and updates selectedUser in UI State.
     */
    fun fetchUserDetails(id: Int) {
        viewModelScope.launch {
            repository.getUser(id).collect { result ->
                _uiState.update { currentState ->
                    when (result) {
                        is Result.Loading -> {
                            currentState.copy(
                                isLoading = true,
                                errorMessage = null
                            )
                        }
                        is Result.Success -> {
                            currentState.copy(
                                isLoading = false,
                                selectedUser = result.data,
                                errorMessage = null
                            )
                        }
                        is Result.Error -> {
                            currentState.copy(
                                isLoading = false,
                                errorMessage = result.exception.localizedMessage ?: "An error occurred"
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * --- INTERVIEW DISCUSSION: VIEWMODEL & STATEFLOW QUESTIONS ---
     *
     * 1. Why StateFlow instead of LiveData?
     *    - LiveData is closely coupled to the Android SDK (forces main thread operations, requires Android components).
     *      StateFlow is pure Kotlin (part of kotlinx.coroutines) and can be used in multiplatform projects (KMP) or domain layers.
     *    - StateFlow is a "hot" flow, always retaining a single value (can be read at any time via `.value`).
     *    - StateFlow conflates emissions automatically: if the same state is emitted twice consecutively, it ignores the duplicate, saving UI layout cycles.
     *
     * 2. Why keep MutableStateFlow private?
     *    - UDF (Unidirectional Data Flow) principle. If a View can modify `uiState.value = newUiState`, it violates single responsibility.
     *      It makes debugging harder because state modifications can happen anywhere. State should only change inside the ViewModel through actions.
     *
     * 3. Lifecycle Awareness & Configuration Changes:
     *    - ViewModels survive configuration changes (e.g. screen rotation, language change) because they are retained in the ViewModelStore.
     *    - When the UI rotates, the Activity is recreated, but it immediately re-subscribes to the public `StateFlow`,
     *      receiving the last cached state instantly without trigger-fetching the API again.
     *
     * 4. Coroutine Cancellation in ViewModels:
     *    - `viewModelScope` is bound to the ViewModel. When the user navigates away and the ViewModel is cleared (onDestroy of host activity/fragment),
     *      the scope is automatically cancelled.
     *    - This cancels all running child coroutines launched inside it (like the Repository flow collection), preventing memory leaks or wasteful background processing.
     */
}
