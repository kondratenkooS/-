package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.PlayerPreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.playerPrefsDataStore by preferencesDataStore(name = "kino_player_prefs")

class PlayerPreferences(private val context: Context) {
    private object Keys {
        val PLAYER_MODE = stringPreferencesKey("player_mode")
    }

    val playerPreference: Flow<PlayerPreference> = context.playerPrefsDataStore.data
        .map { prefs -> PlayerPreference.fromName(prefs[Keys.PLAYER_MODE]) }

    suspend fun setPlayerPreference(pref: PlayerPreference) {
        context.playerPrefsDataStore.edit { prefs ->
            prefs[Keys.PLAYER_MODE] = pref.name
        }
    }
}
