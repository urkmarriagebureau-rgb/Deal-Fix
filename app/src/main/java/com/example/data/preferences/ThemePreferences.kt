package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dealFixDataStore by preferencesDataStore(name = "dealfix_user_prefs")

class ThemePreferences(private val context: Context) {

    companion object {
        private val KEY_DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        private val KEY_PREFERRED_CITY = stringPreferencesKey("preferred_city")
        private val KEY_VOICE_READOUT = booleanPreferencesKey("voice_readout_enabled")
        private val KEY_BRAND_NAME = stringPreferencesKey("cached_brand_name")
        private val KEY_BRAND_LOGO_URI = stringPreferencesKey("cached_brand_logo_uri")
    }

    val isDarkModeFlow: Flow<Boolean?> = context.dealFixDataStore.data.map { prefs ->
        if (prefs.contains(KEY_DARK_MODE)) prefs[KEY_DARK_MODE] else null
    }

    val preferredCityFlow: Flow<String> = context.dealFixDataStore.data.map { prefs ->
        prefs[KEY_PREFERRED_CITY].orEmpty()
    }

    val voiceReadoutFlow: Flow<Boolean> = context.dealFixDataStore.data.map { prefs ->
        prefs[KEY_VOICE_READOUT] ?: false
    }

    val cachedBrandNameFlow: Flow<String> = context.dealFixDataStore.data.map { prefs ->
        prefs[KEY_BRAND_NAME]?.takeIf { it.isNotBlank() } ?: "DEAL FIX"
    }

    val cachedBrandLogoUriFlow: Flow<String> = context.dealFixDataStore.data.map { prefs ->
        prefs[KEY_BRAND_LOGO_URI].orEmpty()
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dealFixDataStore.edit { prefs ->
            prefs[KEY_DARK_MODE] = enabled
        }
    }

    suspend fun setPreferredCity(city: String) {
        context.dealFixDataStore.edit { prefs ->
            prefs[KEY_PREFERRED_CITY] = city.trim()
        }
    }

    suspend fun setVoiceReadout(enabled: Boolean) {
        context.dealFixDataStore.edit { prefs ->
            prefs[KEY_VOICE_READOUT] = enabled
        }
    }

    suspend fun cacheBranding(brandName: String, brandLogoUri: String) {
        context.dealFixDataStore.edit { prefs ->
            prefs[KEY_BRAND_NAME] = brandName.trim().ifBlank { "DEAL FIX" }
            prefs[KEY_BRAND_LOGO_URI] = brandLogoUri.trim()
        }
    }
}
