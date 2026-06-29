package com.example.revolut.transactions.data

import kotlinx.coroutines.delay
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class FakeTransactionApi @Inject constructor() : TransactionApi {

    private var shouldFail = false

    fun setShouldFail(fail: Boolean) {
        shouldFail = fail
    }

    fun getShouldFail(): Boolean = shouldFail

    override suspend fun getTransactions(): List<TransactionDto> {
        delay(1000) // Simulate network delay
        
        if (shouldFail) {
            throw RuntimeException("Network error: Server is temporarily unavailable")
        }

        val categories = listOf("Food", "Income", "Transport", "Shopping", "Entertainment")
        val titles = mapOf(
            "Food" to listOf("Starbucks", "McDonalds", "Burger King", "Sushi House", "Local Bakery"),
            "Income" to listOf("Salary", "Freelance Work", "Dividends Payment", "Tax Refund", "Cashback reward"),
            "Transport" to listOf("Uber", "Lyft", "Train Ticket", "Gas Station", "Metro Card"),
            "Shopping" to listOf("Amazon", "App Store", "Nike Store", "Local Mall", "Bookstore"),
            "Entertainment" to listOf("Netflix", "Spotify", "Cinema Ticket", "Steam Games", "Gym Membership")
        )

        val currencies = listOf("EUR", "GBP", "USD")
        val random = Random(42)

        return List(52) { index ->
            val category = categories[index % categories.size]
            val categoryTitles = titles[category] ?: listOf("Transaction")
            val title = categoryTitles[index % categoryTitles.size]
            
            val baseAmount = when (category) {
                "Income" -> random.nextDouble(100.0, 4500.0)
                "Food" -> -random.nextDouble(3.0, 45.0)
                "Transport" -> -random.nextDouble(5.0, 35.0)
                "Shopping" -> -random.nextDouble(10.0, 350.0)
                else -> -random.nextDouble(8.0, 60.0)
            }
            
            val amount = Math.round(baseAmount * 100.0) / 100.0
            val currency = currencies[index % currencies.size]
            val timestamp = System.currentTimeMillis() - (index * random.nextLong(2, 24) * 60 * 60 * 1000)

            TransactionDto(
                id = UUID.nameUUIDFromBytes("tx_$index".toByteArray()).toString(),
                title = title,
                amount = amount,
                currency = currency,
                timestamp = timestamp,
                category = category
            )
        }
    }
}
