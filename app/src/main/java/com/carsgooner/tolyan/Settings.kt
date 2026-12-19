package com.carsgooner.tolyan

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.dataStore by preferencesDataStore("settings")

@Serializable
data class AppSettings(
    val theme: String = "SYSTEM",
    val autoHighlight: Boolean = true,
    val sort: String = "NEWEST",
    val showPhotos: Boolean = true,
    val compactCards: Boolean = false
) {
    fun themeMode() = ThemeMode.entries
        .find { it.name == theme } ?: ThemeMode.SYSTEM

    fun sortOption() = SortOption.entries
        .find { it.name == sort } ?: SortOption.NEWEST
}

class SettingsManager(context: Context) {

    private val store = context.applicationContext.dataStore

    private val themeKey = stringPreferencesKey("theme")
    private val highlightKey = booleanPreferencesKey("highlight")
    private val sortKey = stringPreferencesKey("sort")
    private val photosKey = booleanPreferencesKey("photos")
    private val compactKey = booleanPreferencesKey("compact")

    val settings: Flow<AppSettings> = store.data.map {
        AppSettings(
            theme = it[themeKey] ?: "SYSTEM",
            autoHighlight = it[highlightKey] ?: true,
            sort = it[sortKey] ?: "NEWEST",
            showPhotos = it[photosKey] ?: true,
            compactCards = it[compactKey] ?: false
        )
    }

    suspend fun save(value: AppSettings) {
        store.edit {
            it[themeKey] = value.theme
            it[highlightKey] = value.autoHighlight
            it[sortKey] = value.sort
            it[photosKey] = value.showPhotos
            it[compactKey] = value.compactCards
        }
    }

    suspend fun setTheme(mode: ThemeMode) {
        store.edit { it[themeKey] = mode.name }
    }

    suspend fun setSort(sort: SortOption) {
        store.edit { it[sortKey] = sort.name }
    }

    suspend fun setHighlight(enabled: Boolean) {
        store.edit { it[highlightKey] = enabled }
    }

    suspend fun setPhotos(enabled: Boolean) {
        store.edit { it[photosKey] = enabled }
    }

    suspend fun setCompact(enabled: Boolean) {
        store.edit { it[compactKey] = enabled }
    }

    suspend fun reset() {
        store.edit { it.clear() }
    }
}
