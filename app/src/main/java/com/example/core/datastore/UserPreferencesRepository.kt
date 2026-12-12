package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.PageSizePreset
import com.example.core.model.ReaderScrollMode
import com.example.core.model.ReadingMode
import com.example.core.model.ThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.apexDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "apex_pdf_studio_prefs"
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themePreset: ThemePreset = ThemePreset.APEX_CYBER_BLUE,
    val defaultReadingMode: ReadingMode = ReadingMode.ORIGINAL,
    val defaultScrollMode: ReaderScrollMode = ReaderScrollMode.VERTICAL_CONTINUOUS,
    val privateReadingMode: Boolean = false,
    val readingHistoryEnabled: Boolean = true,
    val defaultPageSize: PageSizePreset = PageSizePreset.A4
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val DEFAULT_READING_MODE = stringPreferencesKey("default_reading_mode")
        val DEFAULT_SCROLL_MODE = stringPreferencesKey("default_scroll_mode")
        val PRIVATE_READING_MODE = booleanPreferencesKey("private_reading_mode")
        val READING_HISTORY_ENABLED = booleanPreferencesKey("reading_history_enabled")
        val DEFAULT_PAGE_SIZE = stringPreferencesKey("default_page_size")
    }

    val preferences: Flow<UserPreferences> = context.apexDataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themePreset = prefs[Keys.THEME_PRESET]
                ?.let { runCatching { ThemePreset.valueOf(it) }.getOrNull() }
                ?: ThemePreset.APEX_CYBER_BLUE,
            defaultReadingMode = prefs[Keys.DEFAULT_READING_MODE]
                ?.let { runCatching { ReadingMode.valueOf(it) }.getOrNull() }
                ?: ReadingMode.ORIGINAL,
            defaultScrollMode = prefs[Keys.DEFAULT_SCROLL_MODE]
                ?.let { runCatching { ReaderScrollMode.valueOf(it) }.getOrNull() }
                ?: ReaderScrollMode.VERTICAL_CONTINUOUS,
            privateReadingMode = prefs[Keys.PRIVATE_READING_MODE] ?: false,
            readingHistoryEnabled = prefs[Keys.READING_HISTORY_ENABLED] ?: true,
            defaultPageSize = prefs[Keys.DEFAULT_PAGE_SIZE]
                ?.let { runCatching { PageSizePreset.valueOf(it) }.getOrNull() }
                ?: PageSizePreset.A4
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.apexDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemePreset(preset: ThemePreset) {
        context.apexDataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setDefaultReadingMode(mode: ReadingMode) {
        context.apexDataStore.edit { it[Keys.DEFAULT_READING_MODE] = mode.name }
    }

    suspend fun setDefaultScrollMode(mode: ReaderScrollMode) {
        context.apexDataStore.edit { it[Keys.DEFAULT_SCROLL_MODE] = mode.name }
    }

    suspend fun setPrivateReadingMode(enabled: Boolean) {
        context.apexDataStore.edit { it[Keys.PRIVATE_READING_MODE] = enabled }
    }

    suspend fun setReadingHistoryEnabled(enabled: Boolean) {
        context.apexDataStore.edit { it[Keys.READING_HISTORY_ENABLED] = enabled }
    }

    suspend fun setDefaultPageSize(size: PageSizePreset) {
        context.apexDataStore.edit { it[Keys.DEFAULT_PAGE_SIZE] = size.name }
    }
}
