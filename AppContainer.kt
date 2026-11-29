package com.example.di

import android.content.Context
import com.example.data.local.AppPreferences
import com.example.data.local.CatalogLocalCache
import com.example.data.location.LocationHelper
import com.example.data.notifications.OrderNotificationHelper
import com.example.data.remote.OsmMapService
import com.example.data.remote.SupabaseClient
import com.example.data.repository.StoreRepository

class AppContainer private constructor(context: Context) {
    private val appContext = context.applicationContext
    val preferences = AppPreferences(appContext)
    val catalogCache = CatalogLocalCache(appContext)
    val locationHelper = LocationHelper(appContext)
    val notificationHelper = OrderNotificationHelper(appContext).apply {
        ensureChannel()
    }
    val osmMapService = OsmMapService()
    val supabaseClient = SupabaseClient
    val repository = StoreRepository(
        api = supabaseClient.api,
        tokenProvider = supabaseClient.tokenProvider,
        preferences = preferences,
        catalogCache = catalogCache
    )

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun getInstance(context: Context): AppContainer {
            return instance ?: synchronized(this) {
                instance ?: AppContainer(context.applicationContext).also { instance = it }
            }
        }
    }
}
