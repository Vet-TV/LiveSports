package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CollegeSport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "varsity_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val FAVORITE_TEAMS = stringSetPreferencesKey("favorite_teams")
        val SELECTED_SPORT = stringPreferencesKey("selected_sport")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val favoriteTeamKeys: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_TEAMS] ?: emptySet()
    }

    val selectedSport: Flow<CollegeSport> = context.dataStore.data.map { prefs ->
        CollegeSport.fromNameOrDefault(prefs[Keys.SELECTED_SPORT])
    }

    val isDarkTheme: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DARK_THEME] ?: true
    }

    suspend fun toggleFavoriteTeam(favoriteKey: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_TEAMS] ?: emptySet()
            prefs[Keys.FAVORITE_TEAMS] = if (favoriteKey in current) {
                current - favoriteKey
            } else {
                current + favoriteKey
            }
        }
    }

    suspend fun setSelectedSport(sport: CollegeSport) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SELECTED_SPORT] = sport.name
        }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = isDark
        }
    }
}
