package com.hdgdev.confession.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.hdgdev.confession.data.db.dao.ChurchDao
import com.hdgdev.confession.data.db.dao.ChurchDetailsDao
import com.hdgdev.confession.data.db.entity.CachedChurch
import com.hdgdev.confession.data.db.entity.CachedChurchDetails
import dagger.hilt.android.qualifiers.ApplicationContext

@Database(
    entities = [CachedChurch::class, CachedChurchDetails::class],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun churchDao(): ChurchDao
    abstract fun churchDetailsDao(): ChurchDetailsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(@ApplicationContext context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "confession_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
