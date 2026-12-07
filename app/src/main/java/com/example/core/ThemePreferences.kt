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
    val lightContainerHex: Long,
    val gradientStartHex: Long,
    val gradientEndHex: Long
) {
    VIOLET(
        id = "violet",
        titleFa = "بنفش رویال (اصلی)",
        subtitleFa = "درخشش اختصاصی کلیک فیت",
        primaryHex = 0xFFA855F7,
        lightPrimaryHex = 0xFF7C3AED,
        primaryBrightHex = 0xFFE9D5FF,
        secondaryHex = 0xFF22D3EE,
        lightSecondaryHex = 0xFF06B6D4,
        containerHex = 0xFF3B1D6E,
        lightContainerHex = 0xFFEDE9FE,
        gradientStartHex = 0xFF7C3AED,
        gradientEndHex = 0xFFC026D3
    ),
    CYAN(
        id = "cyan",
        titleFa = "فیروزه‌ای نئون",
        subtitleFa = "خنک، مدرن و پرشتاب",
        primaryHex = 0xFF22D3EE,
        lightPrimaryHex = 0xFF0891B2,
        primaryBrightHex = 0xFFA5F3FC,
        secondaryHex = 0xFFA855F7,
        lightSecondaryHex = 0xFF7C3AED,
        containerHex = 0xFF10495C,
        lightContainerHex = 0xFFCFFAFE,
        gradientStartHex = 0xFF0891B2,
        gradientEndHex = 0xFF2563EB
    ),
    CRIMSON(
        id = "crimson",
        titleFa = "یاقوتی پرانرژی",
        subtitleFa = "حداکثر هیجان و رکوردزنی",
        primaryHex = 0xFFFB7185,
        lightPrimaryHex = 0xFFE11D48,
        primaryBrightHex = 0xFFFECDD3,
        secondaryHex = 0xFFFB923C,
        lightSecondaryHex = 0xFFEA580C,
        containerHex = 0xFF5E162B,
        lightContainerHex = 0xFFFFE4E6,
        gradientStartHex = 0xFFE11D48,
        gradientEndHex = 0xFFF97316
    ),
    EMERALD(
        id = "emerald",
        titleFa = "سبز زمردی",
        subtitleFa = "تناسب، طراوت و پایداری",
        primaryHex = 0xFF34D399,
        lightPrimaryHex = 0xFF059669,
        primaryBrightHex = 0xFFA7F3D0,
        secondaryHex = 0xFF38BDF8,
        lightSecondaryHex = 0xFF0284C7,
        containerHex = 0xFF0F4C3A,
        lightContainerHex = 0xFFD1FAE5,
        gradientStartHex = 0xFF059669,
        gradientEndHex = 0xFF0D9488
    ),
    GOLD(
        id = "gold",
        titleFa = "کهربایی قهرمانی",
        subtitleFa = "استایل طلایی و قدرتمند",
        primaryHex = 0xFFFBBF24,
        lightPrimaryHex = 0xFFD97706,
        primaryBrightHex = 0xFFFDE68A,
        secondaryHex = 0xFFA855F7,
        lightSecondaryHex = 0xFF7C3AED,
        containerHex = 0xFF57360A,
        lightContainerHex = 0xFFFEF3C7,
        gradientStartHex = 0xFFD97706,
        gradientEndHex = 0xFFDB2777
    ),
    COBALT(
        id = "cobalt",
        titleFa = "آبی الکتریک",
        subtitleFa = "حرفه‌ای و مصمم",
        primaryHex = 0xFF60A5FA,
        lightPrimaryHex = 0xFF2563EB,
        primaryBrightHex = 0xFFBFDBFE,
        secondaryHex = 0xFF22D3EE,
        lightSecondaryHex = 0xFF0891B2,
        containerHex = 0xFF173A75,
        lightContainerHex = 0xFFDBEAFE,
        gradientStartHex = 0xFF2563EB,
        gradientEndHex = 0xFF7C3AED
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

    // Light athletic mode by default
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
