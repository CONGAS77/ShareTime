package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "sharetime_session")

data class SessionState(
    val currentUserId: String? = null,
    val needsOnboarding: Boolean = false,
    val isLoaded: Boolean = false
)

class SessionPreferences(private val context: Context) {

    private object Keys {
        val USER_ID = stringPreferencesKey("current_user_id")
        val NEEDS_ONBOARDING = booleanPreferencesKey("needs_onboarding")
    }

    val sessionFlow: Flow<SessionState> = context.dataStore.data.map { prefs ->
        SessionState(
            currentUserId = prefs[Keys.USER_ID],
            needsOnboarding = prefs[Keys.NEEDS_ONBOARDING] ?: false,
            isLoaded = true
        )
    }

    suspend fun setSession(userId: String, needsOnboarding: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            prefs[Keys.NEEDS_ONBOARDING] = needsOnboarding
        }
    }

    suspend fun markOnboardingComplete() {
        context.dataStore.edit { prefs ->
            prefs[Keys.NEEDS_ONBOARDING] = false
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs[Keys.NEEDS_ONBOARDING] = false
        }
    }
}
