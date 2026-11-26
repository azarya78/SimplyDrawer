package com.simplydrawer.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "simplydrawer_prefs")

class PreferencesRepository(private val context: Context) {

    private val stateKey = stringPreferencesKey("persisted_state_json")

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val stateFlow: Flow<DrawerPersistedState> = context.dataStore.data.map { prefs ->
        val raw = prefs[stateKey]
        if (raw.isNullOrBlank()) {
            DrawerPersistedState()
        } else {
            runCatching { json.decodeFromString<DrawerPersistedState>(raw) }
                .getOrElse { DrawerPersistedState() }
        }
    }

    suspend fun updateState(transform: (DrawerPersistedState) -> DrawerPersistedState) {
        context.dataStore.edit { prefs ->
            val current = prefs[stateKey]
                ?.let { runCatching { json.decodeFromString<DrawerPersistedState>(it) }.getOrNull() }
                ?: DrawerPersistedState()
            val updated = transform(current)
            prefs[stateKey] = json.encodeToString(updated)
        }
    }

    fun exportToJson(state: DrawerPersistedState): String = json.encodeToString(state)

    fun parseFromJson(rawJson: String): Result<DrawerPersistedState> = runCatching {
        val parsed = json.decodeFromString<DrawerPersistedState>(rawJson)
        require(parsed.tabs.isNotEmpty()) { "Daftar tab pada file backup tidak boleh kosong." }
        parsed
    }
}
