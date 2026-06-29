package com.example.revolut.transactions.domain

data class Transaction(
    val id: String,
    val title: String,
    val amount: Double,
    val currency: String,
    val timestamp: Long,
    val category: String
)
