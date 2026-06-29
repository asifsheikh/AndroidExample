package com.example.revolut.transactions.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionValidatorTest {

    private val validator = TransactionValidator()

    @Test
    fun testValidTransaction() {
        val tx = Transaction(
            id = "1",
            title = "Starbucks",
            amount = -12.99,
            currency = "EUR",
            timestamp = 123456789L,
            category = "Food"
        )
        val result = validator.validate(tx)
        assertTrue(result is TransactionValidator.Result.Valid)
    }

    @Test
    fun testBlankTitle() {
        val tx = Transaction(
            id = "1",
            title = "   ",
            amount = -12.99,
            currency = "EUR",
            timestamp = 123456789L,
            category = "Food"
        )
        val result = validator.validate(tx)
        assertTrue(result is TransactionValidator.Result.Invalid)
        val invalidResult = result as TransactionValidator.Result.Invalid
        assertEquals(1, invalidResult.errors.size)
        assertEquals("Transaction title cannot be empty or blank", invalidResult.errors[0])
    }

    @Test
    fun testZeroAmount() {
        val tx = Transaction(
            id = "1",
            title = "Uber",
            amount = 0.0,
            currency = "GBP",
            timestamp = 123456789L,
            category = "Transport"
        )
        val result = validator.validate(tx)
        assertTrue(result is TransactionValidator.Result.Invalid)
        val invalidResult = result as TransactionValidator.Result.Invalid
        assertEquals(1, invalidResult.errors.size)
        assertEquals("Transaction amount cannot be zero", invalidResult.errors[0])
    }

    @Test
    fun testBlankCurrency() {
        val tx = Transaction(
            id = "1",
            title = "Salary",
            amount = 3500.0,
            currency = "",
            timestamp = 123456789L,
            category = "Income"
        )
        val result = validator.validate(tx)
        assertTrue(result is TransactionValidator.Result.Invalid)
        val invalidResult = result as TransactionValidator.Result.Invalid
        assertEquals(1, invalidResult.errors.size)
        assertEquals("Transaction currency cannot be empty or blank", invalidResult.errors[0])
    }

    @Test
    fun testMultipleErrors() {
        val tx = Transaction(
            id = "1",
            title = "",
            amount = 0.0,
            currency = "  ",
            timestamp = 123456789L,
            category = "Shopping"
        )
        val result = validator.validate(tx)
        assertTrue(result is TransactionValidator.Result.Invalid)
        val invalidResult = result as TransactionValidator.Result.Invalid
        assertEquals(3, invalidResult.errors.size)
    }
}
