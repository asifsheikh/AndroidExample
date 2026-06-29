package com.example.revolut.transactions.di

import com.example.revolut.transactions.data.FakeTransactionApi
import com.example.revolut.transactions.data.TransactionApi
import com.example.revolut.transactions.data.TransactionRepository
import com.example.revolut.transactions.data.TransactionEffectHandlerImpl
import com.example.revolut.transactions.domain.FetchTransactionsUseCase
import com.example.revolut.transactions.domain.TransactionEffectHandler
import com.example.revolut.transactions.domain.TransactionValidator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object TransactionsModule {

    @Provides
    @Singleton
    fun provideTransactionApi(fakeApi: FakeTransactionApi): TransactionApi {
        return fakeApi
    }

    @Provides
    @Singleton
    fun provideTransactionRepository(api: TransactionApi): TransactionRepository {
        return TransactionRepository(api)
    }

    @Provides
    @Singleton
    fun provideTransactionValidator(): TransactionValidator {
        return TransactionValidator()
    }

    @Provides
    @Singleton
    fun provideTransactionEffectHandler(
        fetchTransactionsUseCase: FetchTransactionsUseCase
    ): TransactionEffectHandler {
        return TransactionEffectHandlerImpl(fetchTransactionsUseCase)
    }
}
