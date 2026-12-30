package io.github.rahilanw4r.momo.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.rahilanw4r.momo.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.momoDataStore: DataStore<Preferences> by preferencesDataStore(name = "momo_preferences")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val defaultProviderId: String? = null,
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    val preferences: Flow<UserPreferences> = context.momoDataStore.data.map { prefs ->
        val themeName = prefs[KEY_THEME_MODE]
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM
        UserPreferences(
            themeMode = themeMode,
            useDynamicColor = prefs[KEY_DYNAMIC_COLOR] ?: false,
            onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
            defaultProviderId = prefs[KEY_DEFAULT_PROVIDER_ID],
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.momoDataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.momoDataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.momoDataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDefaultProviderId(providerId: String?) {
        context.momoDataStore.edit { prefs ->
            if (providerId == null) prefs.remove(KEY_DEFAULT_PROVIDER_ID)
            else prefs[KEY_DEFAULT_PROVIDER_ID] = providerId
        }
    }

    suspend fun clearAll() {
        context.momoDataStore.edit { it.clear() }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_DEFAULT_PROVIDER_ID = stringPreferencesKey("default_provider_id")
    }
}
