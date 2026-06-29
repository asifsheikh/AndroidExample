package com.example.revolut.transactions.data

interface TransactionApi {
    suspend fun getTransactions(): List<TransactionDto>
}
