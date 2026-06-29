package com.example.revolut.di

import com.example.revolut.data.CounterEffectHandler
import com.example.revolut.data.CounterRepository
import com.example.revolut.data.CounterRepositoryImpl
import com.example.revolut.domain.EffectHandler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideCounterRepository(): CounterRepository {
        return CounterRepositoryImpl()
    }

    @Provides
    @Singleton
    fun provideEffectHandler(repository: CounterRepository): EffectHandler {
        return CounterEffectHandler(repository)
    }
}
