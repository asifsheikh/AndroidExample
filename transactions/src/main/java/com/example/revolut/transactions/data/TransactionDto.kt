package com.example.revolut.transactions.data

data class TransactionDto(
    val id: String?,
    val title: String?,
    val amount: Double?,
    val currency: String?,
    val timestamp: Long?,
    val category: String?
)
