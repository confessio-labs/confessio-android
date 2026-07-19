package com.hdgdev.confession.di

import com.hdgdev.confession.data.cache.ChurchCache
import com.hdgdev.confession.data.cache.ChurchDetailsCache
import com.hdgdev.confession.data.cache.PersistentChurchDetailsCache
import com.hdgdev.confession.data.cache.PersistentChurchCache
import com.hdgdev.confession.data.repository.ChurchRepositoryImpl
import com.hdgdev.confession.domain.repository.ChurchRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindChurchRepository(impl: ChurchRepositoryImpl): ChurchRepository

    @Binds
    @Singleton
    abstract fun bindChurchCache(impl: PersistentChurchCache): ChurchCache

    @Binds
    @Singleton
    abstract fun bindChurchDetailsCache(impl: PersistentChurchDetailsCache): ChurchDetailsCache
}
