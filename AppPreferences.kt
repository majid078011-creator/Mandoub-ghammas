package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AuthSession
import com.example.domain.model.OrderStatus
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mandoob_ghammas_prefs")

class AppPreferences(private val context: Context) {

    private object Keys {
        val SAVED_ORDER_IDS = stringSetPreferencesKey("saved_order_ids")
        val SAVED_ORDER_STATUSES = stringSetPreferencesKey("saved_order_statuses")
        val SESSION_ROLE = stringPreferencesKey("session_role")
        val SESSION_TOKEN = stringPreferencesKey("session_token")
        val SESSION_USER_ID = stringPreferencesKey("session_user_id")
        val SESSION_FULL_NAME = stringPreferencesKey("session_full_name")
        val SESSION_PHONE = stringPreferencesKey("session_phone")
    }

    val savedOrderIdsFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.SAVED_ORDER_IDS] ?: emptySet()
    }

    val sessionFlow: Flow<AuthSession?> = context.dataStore.data.map { prefs ->
        val roleStr = prefs[Keys.SESSION_ROLE] ?: return@map null
        val token = prefs[Keys.SESSION_TOKEN] ?: return@map null
        val userId = prefs[Keys.SESSION_USER_ID] ?: return@map null
        val role = runCatching { UserRole.valueOf(roleStr) }.getOrNull() ?: return@map null
        if (token.isBlank() || userId.isBlank()) return@map null
        AuthSession(
            role = role,
            accessToken = token,
            userId = userId,
            fullName = prefs[Keys.SESSION_FULL_NAME] ?: role.titleAr,
            phone = prefs[Keys.SESSION_PHONE].orEmpty()
        )
    }

    suspend fun addSavedOrderId(orderId: String) {
        if (orderId.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_ORDER_IDS] ?: emptySet()
            prefs[Keys.SAVED_ORDER_IDS] = current + orderId
        }
    }

    suspend fun getSavedOrderIds(): Set<String> = savedOrderIdsFlow.first()

    suspend fun getKnownOrderStatuses(): Map<String, OrderStatus> {
        val rawSet = context.dataStore.data.map { prefs ->
            prefs[Keys.SAVED_ORDER_STATUSES] ?: emptySet()
        }.first()
        return rawSet.mapNotNull { entry ->
            val separatorIndex = entry.lastIndexOf('|')
            if (separatorIndex <= 0 || separatorIndex >= entry.lastIndex) return@mapNotNull null
            val orderId = entry.substring(0, separatorIndex)
            val statusStr = entry.substring(separatorIndex + 1)
            orderId to OrderStatus.fromApi(statusStr)
        }.toMap()
    }

    suspend fun saveKnownOrderStatuses(statuses: Map<String, OrderStatus>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SAVED_ORDER_STATUSES] = statuses.entries
                .map { (id, status) -> "$id|${status.apiValue}" }
                .toSet()
        }
    }

    suspend fun saveSession(session: AuthSession) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SESSION_ROLE] = session.role.name
            prefs[Keys.SESSION_TOKEN] = session.accessToken
            prefs[Keys.SESSION_USER_ID] = session.userId
            prefs[Keys.SESSION_FULL_NAME] = session.fullName
            prefs[Keys.SESSION_PHONE] = session.phone
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.SESSION_ROLE)
            prefs.remove(Keys.SESSION_TOKEN)
            prefs.remove(Keys.SESSION_USER_ID)
            prefs.remove(Keys.SESSION_FULL_NAME)
            prefs.remove(Keys.SESSION_PHONE)
        }
    }
}
