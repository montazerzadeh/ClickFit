package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "clickfit_prefs")

enum class AppAccentTheme(
    val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val primaryHex: Long,
    val lightPrimaryHex: Long,
    val primaryBrightHex: Long,
    val secondaryHex: Long,
    val lightSecondaryHex: Long,
    val containerHex: Long,
    val lightContainerHex: Long
) {
    VIOLET(
        id = "violet",
        titleFa = "بنفش رویال (اصلی)",
        subtitleFa = "تم اختصاصی کلیک فیت",
        primaryHex = 0xFFA855F7,
        lightPrimaryHex = 0xFF7C3AED,
        primaryBrightHex = 0xFFD8B4FE,
        secondaryHex = 0xFF22D3EE,
        lightSecondaryHex = 0xFF0891B2,
        containerHex = 0xFF3B1D6E,
        lightContainerHex = 0xFFEDE9FE
    ),
    CYAN(
        id = "cyan",
        titleFa = "فیروزه‌ای مدرن",
        subtitleFa = "خنک و شفاف",
        primaryHex = 0xFF06B6D4,
        lightPrimaryHex = 0xFF0891B2,
        primaryBrightHex = 0xFF67E8F9,
        secondaryHex = 0xFFA855F7,
        lightSecondaryHex = 0xFF7C3AED,
        containerHex = 0xFF10495C,
        lightContainerHex = 0xFFCFFAFE
    ),
    CRIMSON(
        id = "crimson",
        titleFa = "یاقوتی پرانرژی",
        subtitleFa = "حداکثر هیجان تمرین",
        primaryHex = 0xFFF43F5E,
        lightPrimaryHex = 0xFFE11D48,
        primaryBrightHex = 0xFFFDA4AF,
        secondaryHex = 0xFFFB923C,
        lightSecondaryHex = 0xFFEA580C,
        containerHex = 0xFF5E162B,
        lightContainerHex = 0xFFFFE4E6
    ),
    EMERALD(
        id = "emerald",
        titleFa = "سبز زمردی",
        subtitleFa = "تناسب و شادابی",
        primaryHex = 0xFF10B981,
        lightPrimaryHex = 0xFF059669,
        primaryBrightHex = 0xFF6EE7B7,
        secondaryHex = 0xFF38BDF8,
        lightSecondaryHex = 0xFF0284C7,
        containerHex = 0xFF0F4C3A,
        lightContainerHex = 0xFFD1FAE5
    ),
    GOLD(
        id = "gold",
        titleFa = "کهربایی قهرمانی",
        subtitleFa = "قدرت و مدال طلا",
        primaryHex = 0xFFF59E0B,
        lightPrimaryHex = 0xFFD97706,
        primaryBrightHex = 0xFFFCD34D,
        secondaryHex = 0xFFA855F7,
        lightSecondaryHex = 0xFF7C3AED,
        containerHex = 0xFF57360A,
        lightContainerHex = 0xFFFEF3C7
    ),
    COBALT(
        id = "cobalt",
        titleFa = "آبی اقیانوسی",
        subtitleFa = "کلاسیک و حرفه‌ای",
        primaryHex = 0xFF3B82F6,
        lightPrimaryHex = 0xFF2563EB,
        primaryBrightHex = 0xFF93C5FD,
        secondaryHex = 0xFF22D3EE,
        lightSecondaryHex = 0xFF0891B2,
        containerHex = 0xFF173A75,
        lightContainerHex = 0xFFDBEAFE
    );

    companion object {
        fun fromId(id: String?): AppAccentTheme =
            entries.firstOrNull { it.id == id } ?: VIOLET
    }
}

class ThemePreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("selected_accent_theme")
    private val darkModeKey = booleanPreferencesKey("is_dark_mode")
    private val avatarKey = stringPreferencesKey("local_avatar_uri")
    private val waterCupsKey = intPreferencesKey("daily_water_cups")
    private val waterDateKey = stringPreferencesKey("daily_water_date")

    val selectedTheme: Flow<AppAccentTheme> = context.dataStore.data.map { prefs ->
        AppAccentTheme.fromId(prefs[themeKey])
    }

    // Light theme is default per user preference
    val isDarkMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    val localAvatarUri: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[avatarKey]
    }

    val waterCupsToday: Flow<Pair<String, Int>> = context.dataStore.data.map { prefs ->
        (prefs[waterDateKey] ?: "") to (prefs[waterCupsKey] ?: 0)
    }

    suspend fun setAccentTheme(theme: AppAccentTheme) {
        context.dataStore.edit { prefs ->
            prefs[themeKey] = theme.id
        }
    }

    suspend fun setDarkMode(dark: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[darkModeKey] = dark
        }
    }

    suspend fun setLocalAvatarUri(uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri.isNullOrBlank()) {
                prefs.remove(avatarKey)
            } else {
                prefs[avatarKey] = uri
            }
        }
    }

    suspend fun setWaterCups(dateKey: String, cups: Int) {
        context.dataStore.edit { prefs ->
            prefs[waterDateKey] = dateKey
            prefs[waterCupsKey] = cups.coerceIn(0, 24)
        }
    }
}
