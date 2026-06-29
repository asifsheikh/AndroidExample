package com.example.revolut.transactions.domain

import com.example.revolut.transactions.data.TransactionRepository
import javax.inject.Inject

/**
 * Domain Use Case responsible for fetching and validating transactions.
 * Encapsulates the core business rules of transaction retrieval and data integrity.
 */
class FetchTransactionsUseCase @Inject constructor(
    private val repository: TransactionRepository,
    private val validator: TransactionValidator
) {

    suspend operator fun invoke(forceRefresh: Boolean = false): List<Transaction> {
        val list = repository.getTransactions(forceRefresh)
        
        // Execute domain data validations
        for (tx in list) {
            if (validator.validate(tx) is TransactionValidator.Result.Invalid) {
                throw RuntimeException("Data validation error: Invalid transactions detected")
            }
        }
        
        return list
    }
}
