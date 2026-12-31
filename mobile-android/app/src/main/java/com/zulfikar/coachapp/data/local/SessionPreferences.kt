package com.zulfikar.coachapp.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "coach_session_prefs")

data class SessionData(
    val token: String? = null,
    val baseUrl: String = SessionPreferences.DEFAULT_BASE_URL,
    val reminderEnabled: Boolean = false
)

class SessionPreferences(private val context: Context) {

    val sessionFlow: Flow<SessionData> = context.dataStore.data.map { prefs ->
        SessionData(
            token = prefs[KEY_TOKEN],
            baseUrl = prefs[KEY_BASE_URL] ?: DEFAULT_BASE_URL,
            reminderEnabled = prefs[KEY_REMINDER_ENABLED] ?: false
        )
    }

    suspend fun saveReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_REMINDER_ENABLED] = enabled
        }
    }

    suspend fun getSession(): SessionData = sessionFlow.first()

    suspend fun saveSession(token: String, baseUrl: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
            prefs[KEY_BASE_URL] = normalizeBaseUrl(baseUrl)
        }
    }

    suspend fun saveBaseUrl(baseUrl: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BASE_URL] = normalizeBaseUrl(baseUrl)
        }
    }

    suspend fun clearToken() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_TOKEN)
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://coach.lasthopes.store/api/"
        private val KEY_TOKEN = stringPreferencesKey("auth_token")
        private val KEY_BASE_URL = stringPreferencesKey("base_url")
        private val KEY_REMINDER_ENABLED = booleanPreferencesKey("morning_reminder_enabled")

        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return DEFAULT_BASE_URL
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "http://$trimmed"
            }
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }
    }
}
