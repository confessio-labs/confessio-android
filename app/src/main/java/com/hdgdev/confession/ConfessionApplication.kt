package com.hdgdev.confession

import android.app.Application
import com.hdgdev.confession.data.cache.CacheCleanupService
import dagger.hilt.android.HiltAndroidApp
import org.maplibre.android.MapLibre
import javax.inject.Inject

@HiltAndroidApp
class ConfessionApplication : Application() {
    @Inject lateinit var cacheCleanupService: CacheCleanupService

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
        cacheCleanupService.cleanup()
    }
}