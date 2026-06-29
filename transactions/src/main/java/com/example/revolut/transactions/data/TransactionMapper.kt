package com.example.revolut.transactions.data

import com.example.revolut.transactions.domain.Transaction

fun TransactionDto.toDomain(): Transaction = Transaction(
    id = this.id.orEmpty(),
    title = this.title.orEmpty(),
    amount = this.amount ?: 0.0,
    currency = this.currency.orEmpty(),
    timestamp = this.timestamp ?: 0L,
    category = this.category.orEmpty()
)

fun List<TransactionDto>.toDomainList(): List<Transaction> = this.map { it.toDomain() }
