@file:OptIn(ExperimentalCoroutinesApi::class)

package com.example.revolut.transactions.sample.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

// =======================================================
// MainDispatcherRule
// =======================================================

class MainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher()
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

// =======================================================
// Sample classes
// =======================================================

data class User(
    val id: Int,
    val name: String
)

interface UserRepository {
    suspend fun getUsers(): Result<List<User>>
}

class GetUsersUseCase(
    private val repository: UserRepository
) {
    suspend operator fun invoke(): Result<List<User>> =
        repository.getUsers()
}

sealed interface UserUiState {
    data object Loading : UserUiState
    data class Success(val users: List<User>) : UserUiState
    data class Error(val message: String) : UserUiState
}

// =======================================================
// ViewModel
// =======================================================

class UserViewModel(
    private val getUsers: GetUsersUseCase
) : ViewModel() {

    private val _state =
        MutableStateFlow<UserUiState>(UserUiState.Loading)

    val state = _state.asStateFlow()

    fun loadUsers() {
        viewModelScope.launch {

            _state.value = UserUiState.Loading

            getUsers()
                .onSuccess {
                    _state.value =
                        UserUiState.Success(it)
                }
                .onFailure {
                    _state.value =
                        UserUiState.Error(
                            it.message ?: "Unknown Error"
                        )
                }
        }
    }
}

// =======================================================
// Tests
// =======================================================

class UserViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = mock<UserRepository>()

    private lateinit var viewModel: UserViewModel

    @Before
    fun setup() {
        viewModel = UserViewModel(
            GetUsersUseCase(repository)
        )
    }

    @Test
    fun `loadUsers emits Success`() = runTest {

        val users = listOf(
            User(1, "Alice")
        )

        whenever(repository.getUsers())
            .thenReturn(Result.success(users))

        viewModel.loadUsers()

        mainDispatcherRule.dispatcher.scheduler
            .advanceUntilIdle()

        assertEquals(
            UserUiState.Success(users),
            viewModel.state.value
        )
    }

    @Test
    fun `loadUsers emits Error`() = runTest {

        whenever(repository.getUsers())
            .thenReturn(
                Result.failure(
                    RuntimeException("Network Error")
                )
            )

        viewModel.loadUsers()

        mainDispatcherRule.dispatcher.scheduler
            .advanceUntilIdle()

        assertEquals(
            UserUiState.Error("Network Error"),
            viewModel.state.value
        )
    }

    @Test
    fun `loadUsers first emits Loading then Success`() = runTest {

        val users = listOf(
            User(1, "Alice")
        )

        whenever(repository.getUsers())
            .thenReturn(Result.success(users))

        viewModel.loadUsers()

        // Coroutine has not executed yet
        assertEquals(
            UserUiState.Loading,
            viewModel.state.value
        )

        mainDispatcherRule.dispatcher.scheduler
            .advanceUntilIdle()

        // Coroutine completed
        assertEquals(
            UserUiState.Success(users),
            viewModel.state.value
        )
    }
}