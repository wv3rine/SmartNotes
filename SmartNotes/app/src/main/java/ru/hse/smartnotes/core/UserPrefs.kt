package ru.hse.smartnotes.core

import android.content.Context
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "user_prefs")

class UserPrefs(private val context: Context) {

    companion object {
        private val FONT_SIZE_SP = intPreferencesKey("font_size_sp")
        const val DEFAULT_FONT_SIZE = 16
        const val MIN_FONT_SIZE = 12
        const val MAX_FONT_SIZE = 24
    }

    val fontSizeSp: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[FONT_SIZE_SP] ?: DEFAULT_FONT_SIZE
    }

    suspend fun setFontSizeSp(value: Int) {
        val v = value.coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE)
        context.dataStore.edit { it[FONT_SIZE_SP] = v }
    }
}