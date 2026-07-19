package com.hdgdev.confession.di

import android.content.Context
import com.hdgdev.confession.data.db.AppDatabase
import com.hdgdev.confession.data.db.dao.ChurchDao
import com.hdgdev.confession.data.db.dao.ChurchDetailsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.getDatabase(context)
    }

    @Provides
    @Singleton
    fun provideChurchDao(database: AppDatabase): ChurchDao {
        return database.churchDao()
    }

    @Provides
    @Singleton
    fun provideChurchDetailsDao(database: AppDatabase): ChurchDetailsDao {
        return database.churchDetailsDao()
    }
}
