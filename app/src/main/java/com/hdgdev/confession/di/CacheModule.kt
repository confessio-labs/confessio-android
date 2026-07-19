package com.hdgdev.confession.di

import com.hdgdev.confession.data.cache.MemoryChurchCache
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CacheModule {

    @Provides
    @Singleton
    fun provideMemoryChurchCache(): MemoryChurchCache {
        return MemoryChurchCache()
    }
}