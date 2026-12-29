package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pulsoDataStore: DataStore<Preferences> by preferencesDataStore(name = "pulso_preferences")

data class AppPreferences(
    val lastUsedSubjectId: String = "",
    val activeProfileId: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LAST_USED_SUBJECT_ID = stringPreferencesKey("last_used_subject_id")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
    }

    val preferencesFlow: Flow<AppPreferences> = context.pulsoDataStore.data.map { prefs ->
        AppPreferences(
            lastUsedSubjectId = prefs[Keys.LAST_USED_SUBJECT_ID] ?: "",
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "",
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.SYSTEM)
            } ?: ThemeMode.SYSTEM,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
        )
    }

    suspend fun setLastUsedSubjectId(subjectId: String) {
        context.pulsoDataStore.edit { it[Keys.LAST_USED_SUBJECT_ID] = subjectId }
    }

    suspend fun setActiveProfileId(profileId: String) {
        context.pulsoDataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = profileId }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.pulsoDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.pulsoDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }
}
