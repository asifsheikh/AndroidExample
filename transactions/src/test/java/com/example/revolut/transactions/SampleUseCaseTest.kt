@file:OptIn(ExperimentalCoroutinesApi::class)

package com.example.revolut.transactions.sample.usecase

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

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
    suspend operator fun invoke(): Result<List<User>> {
        return repository.getUsers()
    }
}

// =======================================================
// Tests
// =======================================================

class GetUsersUseCaseTest {

    private val repository = mock<UserRepository>()

    private val useCase = GetUsersUseCase(repository)

    @Test
    fun `invoke returns Success when repository succeeds`() = runTest {

        // Arrange
        val users = listOf(
            User(1, "Alice"),
            User(2, "Bob")
        )

        whenever(repository.getUsers())
            .thenReturn(Result.success(users))

        // Act
        val result = useCase()

        // Assert
        assertEquals(Result.success(users), result)

        verify(repository).getUsers()
    }

    @Test
    fun `invoke returns Failure when repository fails`() = runTest {

        // Arrange
        val exception = RuntimeException("Network Error")

        whenever(repository.getUsers())
            .thenReturn(Result.failure(exception))

        // Act
        val result = useCase()

        // Assert
        assertEquals(Result.failure<List<User>>(exception), result)

        verify(repository).getUsers()
    }
}