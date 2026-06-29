package com.example.revolut.transactions.domain

class TransactionValidator {

    sealed interface Result {
        data object Valid : Result
        data class Invalid(val errors: List<String>) : Result
    }

    fun validate(transaction: Transaction): Result {
        val errors = mutableListOf<String>()

        if (transaction.title.isBlank()) {
            errors.add("Transaction title cannot be empty or blank")
        }
        if (transaction.amount == 0.0) {
            errors.add("Transaction amount cannot be zero")
        }
        if (transaction.currency.isBlank()) {
            errors.add("Transaction currency cannot be empty or blank")
        }

        return if (errors.isEmpty()) {
            Result.Valid
        } else {
            Result.Invalid(errors)
        }
    }
}
